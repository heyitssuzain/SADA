package com.sada.audio.content

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Merge rules for catalog updates.
 *
 * A newer review always wins. An older bundled or cached review can never reactivate a
 * recording that a maintainer suspended or rejected with a later timestamp.
 */
object RegistryMerge {

    fun toWrite(
        existing: Map<String, VerifiedRecording>,
        incoming: List<VerifiedRecording>
    ): List<VerifiedRecording> = incoming.filter { candidate ->
        val current = existing[candidate.recordingId]
        current == null || candidate.reviewedAtEpochMs > current.reviewedAtEpochMs
    }
}

/** Version policy for a signed catalog manifest. */
object RegistryUpdatePolicy {

    sealed interface Decision {
        data object Accept : Decision
        data class Reject(val reason: String) : Decision
    }

    /**
     * Refuses a manifest whose catalog version is older than what is already installed.
     * Equal versions are allowed because a maintainer may publish a corrected review with a
     * newer `reviewedAt` without bumping the whole catalog version.
     */
    fun evaluate(
        manifestVersion: Int,
        installedVersion: Int,
        schemaVersion: Int = 1
    ): Decision {
        if (schemaVersion != 1) {
            return Decision.Reject("Unsupported manifest schema version $schemaVersion")
        }
        if (manifestVersion <= 0) return Decision.Reject("Manifest has no catalog version")
        if (manifestVersion < installedVersion) {
            return Decision.Reject(
                "Manifest catalog version $manifestVersion is older than installed $installedVersion"
            )
        }
        return Decision.Accept
    }
}

data class SignedManifestPayload(
    val rawJson: String,
    val signatureBase64: String
)

interface SignedManifestFetcher {
    suspend fun fetch(manifestUrl: String): Result<SignedManifestPayload>
}

/**
 * Fetches a JSON manifest and its detached RSA/SHA-256 signature from static hosting.
 *
 * Convention: the manifest lives at [manifestUrl] and the signature is the same URL with
 * `.sig` appended, containing standard Base64. No custom backend is involved.
 */
class HttpSignedManifestFetcher(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
) : SignedManifestFetcher {

    override suspend fun fetch(manifestUrl: String): Result<SignedManifestPayload> =
        withContext(Dispatchers.IO) {
            if (manifestUrl.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("No manifest URL"))
            }
            runCatching {
                val manifest = getText(manifestUrl, MAX_MANIFEST_BYTES)
                val signature = getText("$manifestUrl.sig", MAX_SIGNATURE_BYTES)
                SignedManifestPayload(manifest, signature)
            }
        }

    private fun getText(url: String, maxBytes: Long): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json, text/plain, */*")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Catalog request failed with HTTP ${response.code}")
            }
            val body = response.body ?: throw IllegalStateException("Empty catalog response")
            val length = body.contentLength()
            if (length > maxBytes) throw IllegalStateException("Catalog response is too large")
            val bytes = body.bytes()
            if (bytes.size > maxBytes) throw IllegalStateException("Catalog response is too large")
            return bytes.toString(Charsets.UTF_8)
        }
    }

    private companion object {
        const val MAX_MANIFEST_BYTES = 4L * 1024 * 1024
        const val MAX_SIGNATURE_BYTES = 16L * 1024
    }
}

/**
 * Applies one signed catalog update. All I/O runs off the caller's thread; the UI only sees a
 * short outcome after the registry transaction has completed.
 */
class RegistryUpdater(
    private val repository: RegistryRepository,
    private val fetcher: SignedManifestFetcher,
    private val manifestUrl: String,
    private val publicKeyBase64: String
) {

    data class Outcome(
        val configured: Boolean,
        val accepted: Boolean,
        val applied: Int = 0,
        val rejected: Int = 0,
        val message: String
    )

    suspend fun update(): Outcome {
        if (manifestUrl.isBlank() || publicKeyBase64.isBlank()) {
            return Outcome(
                configured = false,
                accepted = false,
                message = "No signed catalog channel is configured in this build."
            )
        }
        val payload = fetcher.fetch(manifestUrl).getOrElse {
            return Outcome(false, false, message = "Catalog download failed: ${it.message}")
        }
        val verified = RegistryManifestVerifier.verify(
            raw = payload.rawJson.toByteArray(Charsets.UTF_8),
            signatureBase64 = payload.signatureBase64,
            publicKeyBase64 = publicKeyBase64
        )
        if (!verified) {
            return Outcome(true, false, message = "Catalog signature verification failed.")
        }
        val version = runCatching {
            Json { ignoreUnknownKeys = true }
                .decodeFromString<RegistryAssetDto>(payload.rawJson)
        }.getOrElse {
            return Outcome(true, false, message = "Catalog manifest is malformed.")
        }
        val decision = RegistryUpdatePolicy.evaluate(
            manifestVersion = version.catalogVersion,
            installedVersion = repository.installedCatalogVersion(),
            schemaVersion = version.schemaVersion
        )
        if (decision is RegistryUpdatePolicy.Decision.Reject) {
            return Outcome(true, false, message = decision.reason)
        }
        val result = repository.applySignedManifest(
            rawJson = payload.rawJson,
            signatureBase64 = payload.signatureBase64,
            publicKeyBase64 = publicKeyBase64
        )
        return Outcome(
            configured = true,
            accepted = result.accepted,
            applied = result.applied,
            rejected = result.rejected,
            message = result.message
        )
    }
}
