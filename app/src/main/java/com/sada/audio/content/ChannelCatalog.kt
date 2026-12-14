package com.sada.audio.content

import android.content.Context
import android.util.Log
import com.sada.audio.data.preferences.SadaPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.util.Locale

/** High-level grouping used by the verified channel directory. */
enum class ChannelCategory(val key: String, val label: String) {
    RECITER("NAAT", "Reciters & Naat artists"),
    NASHEED("NASHEED", "Nasheed artists"),
    SCHOLAR("SCHOLAR", "Scholars"),
    QURAN("QURAN", "Quran reciters"),
    ORGANIZATION("ORGANIZATION", "Organisations & media");

    val contentCategory: ContentCategory?
        get() = when (this) {
            RECITER -> ContentCategory.NAAT
            NASHEED -> ContentCategory.NASHEED
            QURAN -> ContentCategory.QURAN
            SCHOLAR, ORGANIZATION -> ContentCategory.LECTURE
        }

    companion object {
        fun fromKey(key: String?): ChannelCategory =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: ORGANIZATION
    }
}

/**
 * Directory views requested by the product brief. A channel can belong to more than one view;
 * these are filters, not exclusive labels.
 */
enum class ChannelDirectory(val label: String) {
    ALL("All"),
    RECITERS("Reciters"),
    ORGANIZATIONS("Organisations"),
    SCHOLARS("Scholars"),
    QURAN("Quran"),
    INTERNATIONAL("International"),
    DAWAT_E_ISLAMI("Dawat-e-Islami")
}

@Serializable
data class IslamicChannel(
    val channelId: String,
    val name: String,
    val handle: String = "",
    val url: String = "",
    val category: String = "ORGANIZATION",
    val language: String = "en",
    val country: String = "",
    val artworkUrl: String = "",
    val verified: Boolean = false,
    val source: String = "",
    val verifiedAt: String = "",
    val network: String? = null,
    val featured: Boolean = false,
    val aliases: List<String> = emptyList()
) {
    val categoryType: ChannelCategory get() = ChannelCategory.fromKey(category)
    val displayHandle: String get() = if (handle.startsWith("@")) handle else "@$handle"

    val isInternational: Boolean
        get() = language.lowercase() !in setOf("ur", "hi", "bn") ||
            country.uppercase() !in setOf("PK", "IN", "BD")

    val isDawatNetwork: Boolean
        get() = network.equals("DAWAT_E_ISLAMI", ignoreCase = true)

    fun matchesDirectory(directory: ChannelDirectory): Boolean = when (directory) {
        ChannelDirectory.ALL -> true
        ChannelDirectory.RECITERS -> categoryType == ChannelCategory.RECITER ||
            categoryType == ChannelCategory.NASHEED
        ChannelDirectory.ORGANIZATIONS -> categoryType == ChannelCategory.ORGANIZATION
        ChannelDirectory.SCHOLARS -> categoryType == ChannelCategory.SCHOLAR
        ChannelDirectory.QURAN -> categoryType == ChannelCategory.QURAN
        ChannelDirectory.INTERNATIONAL -> isInternational
        ChannelDirectory.DAWAT_E_ISLAMI -> isDawatNetwork
    }

    fun matches(query: String): Boolean {
        val needle = query.trim().lowercase(Locale.ROOT)
        if (needle.isBlank()) return true
        return name.lowercase(Locale.ROOT).contains(needle) ||
            handle.lowercase(Locale.ROOT).contains(needle) ||
            categoryType.label.lowercase(Locale.ROOT).contains(needle) ||
            language.lowercase(Locale.ROOT).contains(needle) ||
            country.lowercase(Locale.ROOT).contains(needle) ||
            aliases.any { it.lowercase(Locale.ROOT).contains(needle) }
    }
}

@Serializable
data class IslamicChannelCatalog(
    val version: Int = 1,
    val verifiedAt: String = "",
    val source: String = "",
    val channels: List<IslamicChannel> = emptyList()
)

/**
 * Reads the bundled directory of official channels, with an optional local override.
 *
 * The bundled file is the source of truth for this build. An override is only accepted when it
 * parses and contains at least one channel; malformed input never replaces a working catalog.
 * Verification means "this exact channel id and handle resolve to the named official page" —
 * it does not claim that every upload by the channel is doctrinally reviewed.
 */
class ChannelCatalogRepository(
    context: Context,
    private val preferences: SadaPreferences
) {
    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }

    private val _catalog = MutableStateFlow(IslamicChannelCatalog())
    val catalog: StateFlow<IslamicChannelCatalog> = _catalog.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    suspend fun load() = withContext(Dispatchers.IO) {
        if (_loaded.value) return@withContext
        val override = runCatching { preferences.channelCatalogOverride.first() }.getOrDefault("")
        val parsed = decode(override) ?: decode(readAsset())
        if (parsed != null) {
            _catalog.value = parsed
        } else {
            Log.e(TAG, "Verified channel catalog could not be read")
        }
        _loaded.value = true
    }

    fun all(): List<IslamicChannel> = _catalog.value.channels

    fun featuredArtist(): IslamicChannel? =
        all().firstOrNull { it.featured } ?: all().firstOrNull { it.channelId == HAFIZ_CHANNEL_ID }

    fun channel(channelId: String): IslamicChannel? =
        all().firstOrNull { it.channelId == channelId }

    fun verifiedChannelIds(): Set<String> = all().map { it.channelId }.toSet()

    fun search(
        query: String,
        directory: ChannelDirectory = ChannelDirectory.ALL,
        language: String? = null,
        followedIds: Set<String> = emptySet()
    ): List<IslamicChannel> {
        val matches = all().filter { channel ->
            channel.matchesDirectory(directory) &&
                (language.isNullOrBlank() || channel.language.equals(language, ignoreCase = true)) &&
                channel.matches(query)
        }
        return matches.sortedWith(
            compareByDescending<IslamicChannel> { it.channelId in followedIds }
                .thenByDescending { it.featured }
                .thenBy { it.name.lowercase(Locale.ROOT) }
        )
    }

    fun languages(): List<String> =
        all().map { it.language.lowercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()

    private fun readAsset(): String = runCatching {
        appContext.assets.open(BUNDLED_ASSET).bufferedReader().use { it.readText() }
    }.getOrDefault("")

    private fun decode(raw: String): IslamicChannelCatalog? {
        if (raw.isBlank()) return null
        return runCatching {
            val catalog = json.decodeFromString<IslamicChannelCatalog>(raw)
            if (catalog.channels.isEmpty()) null else catalog
        }.getOrNull()
    }

    companion object {
        private const val TAG = "SadaChannels"
        private const val BUNDLED_ASSET = "catalog/islamic_channels.json"
        const val HAFIZ_CHANNEL_ID = "UCbbgJ-EH05HwinbdVawQj6g"
    }
}
