package com.sada.audio.content

import android.content.Context
import android.util.Log
import com.sada.audio.BuildConfig
import com.sada.audio.data.artwork.ArtworkUrlResolver
import com.sada.audio.domain.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * The read-only view the gateway needs.
 *
 * Keeping the gate behind this tiny interface means authorization rules can be tested as
 * pure JVM logic, while the shipped registry remains the only implementation.
 */
interface VerifiedRegistryView {
    fun record(id: String): VerifiedRecording?
}

/**
 * Owns the authoritative, on-device registry of reviewed recordings.
 *
 * The registry is loaded once from the bundled asset and then observed from Room. A signed
 * manifest can add or change entries later; unsigned input is rejected. Nothing in the search
 * path can write here, which is what makes approval independent of keywords and titles.
 */
class RegistryRepository(
    context: Context,
    private val dao: RegistryDao
) : VerifiedRegistryView {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _lastSeedError = MutableStateFlow<String?>(null)
    val lastSeedError: StateFlow<String?> = _lastSeedError.asStateFlow()

    val records: StateFlow<List<VerifiedRecording>> = dao.observeAll()
        .map { rows -> rows.mapNotNull { it.toDomain() } }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val byId: StateFlow<Map<String, VerifiedRecording>> = records
        .map { list -> list.associateBy { it.recordingId } }
        .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        try {
            // Always read the bundled asset: an app update may add recordings. Merge rules
            // below make sure an older bundled review can never overwrite a newer signed
            // correction (for example a suspension).
            val raw = appContext.assets.open(BUNDLED_ASSET).bufferedReader().use { it.readText() }
            val asset = json.decodeFromString<RegistryAssetDto>(raw)
            val mapped = RegistryMapper.map(asset)
            val applied = mergeEntries(mapped.entries)
            Log.i(TAG, "Bundled registry applied=$applied, rejected=${mapped.rejectedCount}")
        } catch (t: Throwable) {
            _lastSeedError.value = t.message ?: t::class.java.simpleName
            Log.e(TAG, "Registry seed failed", t)
        } finally {
            _ready.value = true
        }
    }

    fun approved(category: ContentCategory? = null): List<VerifiedRecording> =
        records.value.filter {
            it.status == VerificationStatus.APPROVED &&
                (category == null || it.category == category)
        }

    override fun record(id: String): VerifiedRecording? = byId.value[id]

    fun tracksFor(category: ContentCategory): List<Track> =
        approved(category)
            .sortedWith(compareBy({ it.creator.lowercase() }, { it.title.lowercase() }))
            .map(::toTrack)

    fun tracksByCreator(creator: String): List<Track> =
        approved()
            .filter { it.creator.equals(creator, ignoreCase = true) }
            .map(::toTrack)

    fun creators(): List<Pair<String, Int>> =
        approved()
            .groupingBy { it.creator }
            .eachCount()
            .toList()
            .sortedByDescending { it.second }

    fun toTrack(record: VerifiedRecording): Track = Track(
        id = record.recordingId,
        title = record.title,
        artist = record.creator,
        durationSeconds = record.durationSeconds,
        artworkUrl = ArtworkUrlResolver.bestUrl(record.recordingId, null),
        provider = record.provider.key
    )

    /**
     * Applies a reviewed manifest. The signature is verified over the exact bytes received,
     * so a modified entry invalidates the whole update. Existing entries are only replaced by
     * a review that is at least as new, which prevents an old feed from re-approving a
     * suspended recording.
     */
    suspend fun applySignedManifest(
        rawJson: String,
        signatureBase64: String,
        publicKeyBase64: String = BuildConfig.REGISTRY_PUBLIC_KEY
    ): ManifestImportResult = withContext(Dispatchers.IO) {
        val key = publicKeyBase64.trim()
        if (key.isEmpty()) {
            return@withContext ManifestImportResult(false, 0, 0, "No registry public key configured")
        }
        if (!RegistryManifestVerifier.verify(rawJson.toByteArray(Charsets.UTF_8), signatureBase64, key)) {
            return@withContext ManifestImportResult(false, 0, 0, "Signature verification failed")
        }
        val asset = runCatching { json.decodeFromString<RegistryAssetDto>(rawJson) }
            .getOrElse {
                return@withContext ManifestImportResult(false, 0, 0, "Malformed manifest")
            }
        val mapped = RegistryMapper.map(asset)
        val installed = dao.maxCatalogVersion() ?: 0
        val decision = RegistryUpdatePolicy.evaluate(
            manifestVersion = asset.catalogVersion,
            installedVersion = installed,
            schemaVersion = asset.schemaVersion
        )
        if (decision is RegistryUpdatePolicy.Decision.Reject) {
            return@withContext ManifestImportResult(false, 0, mapped.rejectedCount, decision.reason)
        }
        val applied = mergeEntries(mapped.entries)
        ManifestImportResult(
            accepted = true,
            applied = applied,
            rejected = mapped.rejectedCount,
            message = "Registry updated"
        )
    }

    suspend fun installedCatalogVersion(): Int = withContext(Dispatchers.IO) {
        dao.maxCatalogVersion() ?: 0
    }

    private suspend fun mergeEntries(incoming: List<VerifiedRecording>): Int {
        if (incoming.isEmpty()) return 0
        val ids = incoming.map { it.recordingId }
        val existing = dao.findMany(ids).mapNotNull { it.toDomain() }.associateBy { it.recordingId }
        val toWrite = RegistryMerge.toWrite(existing, incoming)
        dao.upsertAll(toWrite.map(VerifiedRecordingEntity::fromDomain))
        return toWrite.size
    }

    data class ManifestImportResult(
        val accepted: Boolean,
        val applied: Int,
        val rejected: Int,
        val message: String
    )

    companion object {
        private const val TAG = "SadaRegistry"
        private const val BUNDLED_ASSET = "registry/approved_recordings.json"
    }
}

/** RSA/SHA-256 signature verification over the raw manifest bytes. */
object RegistryManifestVerifier {

    fun verify(raw: ByteArray, signatureBase64: String, publicKeyBase64: String): Boolean = runCatching {
        val keyBytes = Base64.getDecoder().decode(publicKeyBase64)
        val key = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(keyBytes))
        val signature = Signature.getInstance("SHA256withRSA")
        signature.initVerify(key)
        signature.update(raw)
        signature.verify(Base64.getDecoder().decode(signatureBase64))
    }.getOrDefault(false)
}
