package com.sada.audio.content

import com.sada.audio.data.preferences.SadaPreferences
import com.sada.audio.domain.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Personal listening preferences for Islamic audio.
 *
 * Categories are the twelve discovery lanes, so a toggle maps directly onto a discovery plan.
 * Channel sets store stable YouTube channel ids, never display names alone. Unknown ids are
 * harmless: a catalog update can remove a channel without breaking a saved preference.
 */
@Serializable
data class IslamicAudioPreferences(
    val enabledCategories: Set<String> = DiscoveryLane.entries.map { it.key }.toSet(),
    val followedReciters: Set<String> = emptySet(),
    val followedScholars: Set<String> = emptySet(),
    val followedChannels: Set<String> = emptySet(),
    val disabledChannels: Set<String> = emptySet(),
    val excludedCategories: Set<String> = emptySet(),
    val blockedChannels: Set<String> = emptySet(),
    val onlyFollowed: Boolean = false,
    val includeOtherVerified: Boolean = true,
    val includeNewDiscoveries: Boolean = true,
    val hideUnverified: Boolean = false
) {
    fun isCategoryEnabled(laneKey: String): Boolean =
        laneKey in enabledCategories && laneKey !in excludedCategories

    fun isFollowed(channelId: String?, artist: String?): Boolean {
        if (!channelId.isNullOrBlank() && channelId in followedChannels) return true
        val name = artist?.trim().orEmpty()
        return name.isNotEmpty() &&
            (followedReciters.any { it.equals(name, ignoreCase = true) } ||
                followedScholars.any { it.equals(name, ignoreCase = true) })
    }

    fun isBlocked(channelId: String?): Boolean =
        !channelId.isNullOrBlank() && channelId in blockedChannels

    fun isDisabled(channelId: String?): Boolean =
        !channelId.isNullOrBlank() && channelId in disabledChannels
}

object IslamicAudioPreferencesCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun decode(raw: String?): IslamicAudioPreferences {
        if (raw.isNullOrBlank()) return IslamicAudioPreferences()
        return runCatching { json.decodeFromString<IslamicAudioPreferences>(raw) }
            .getOrDefault(IslamicAudioPreferences())
    }

    fun encode(value: IslamicAudioPreferences): String = json.encodeToString(value)
}

/**
 * Pure filtering and ranking used by Home, Search, channel pages and search suggestions.
 * Kept free of Android so the rules can be unit-tested on the JVM.
 */
object AudioPreferenceFilter {

    /** Best-effort lane for a track. Uses explicit category metadata before live classification. */
    fun laneFor(track: Track): DiscoveryLane {
        val title = track.title.lowercase()
        val category = ContentCategory.fromKey(track.categoryKey)
            ?: ContentClassifier.assess(track).category
        return when (category) {
            ContentCategory.NAAT -> DiscoveryLane.NAAT
            ContentCategory.NASHEED ->
                if (track.language.equals("ar", ignoreCase = true)) DiscoveryLane.NASHEED_ARABIC
                else DiscoveryLane.NASHEED_URDU
            ContentCategory.MANQABAT -> DiscoveryLane.MANQABAT
            ContentCategory.HAMD -> DiscoveryLane.HAMD
            ContentCategory.QURAN ->
                if (title.contains("tafsir") || title.contains("tafseer") || title.contains("lesson"))
                    DiscoveryLane.TAFSIR
                else DiscoveryLane.QURAN
            ContentCategory.DUROOD -> DiscoveryLane.DUROOD
            ContentCategory.DUA -> DiscoveryLane.DUA
            ContentCategory.LECTURE -> when {
                title.contains("podcast") -> DiscoveryLane.PODCAST
                track.language.equals("ur", ignoreCase = true) ||
                    title.contains("bayan") ||
                    title.contains("taqreer") -> DiscoveryLane.BAYAN
                else -> DiscoveryLane.LECTURE
            }
            null -> DiscoveryLane.LECTURE
        }
    }

    fun isFollowed(track: Track, preferences: IslamicAudioPreferences): Boolean =
        preferences.isFollowed(track.channelId, track.artist) ||
            preferences.isFollowed(track.channelId, track.channel)

    fun allows(
        track: Track,
        preferences: IslamicAudioPreferences,
        verifiedChannelIds: Set<String>
    ): Boolean {
        val channelId = track.channelId
        if (preferences.isBlocked(channelId) || preferences.isDisabled(channelId)) return false

        val lane = laneFor(track)
        if (!preferences.isCategoryEnabled(lane.key)) return false

        val verified = !channelId.isNullOrBlank() && channelId in verifiedChannelIds
        val followed = isFollowed(track, preferences)

        if (preferences.onlyFollowed && !followed) return false
        if (preferences.hideUnverified && !verified) return false
        if (!preferences.includeNewDiscoveries && !verified) return false
        if (!preferences.includeOtherVerified && verified && !followed) return false
        return true
    }

    fun allowAll(
        tracks: List<Track>,
        preferences: IslamicAudioPreferences,
        verifiedChannelIds: Set<String>
    ): List<Track> = tracks
        .distinctBy { it.id }
        .filter { allows(it, preferences, verifiedChannelIds) }

    /** Followed channels first, then verified channels, then everything else (stable order). */
    fun rank(
        tracks: List<Track>,
        preferences: IslamicAudioPreferences,
        verifiedChannelIds: Set<String>
    ): List<Track> = tracks
        .distinctBy { it.id }
        .sortedWith(
            compareByDescending<Track> { isFollowed(it, preferences) }
                .thenByDescending { !it.channelId.isNullOrBlank() && it.channelId in verifiedChannelIds }
        )
}

/**
 * Android-facing repository over DataStore. Keeps all mutations in one place so every screen
 * writes the same shape and a catalog/toggle change is immediately visible everywhere.
 */
class IslamicAudioPreferencesRepository(
    private val preferences: SadaPreferences,
    private val catalog: ChannelCatalogRepository
) {
    val flow: Flow<IslamicAudioPreferences> = preferences.islamicAudioPreferences

    val followedChannels: Flow<List<IslamicChannel>> = combine(
        flow,
        catalog.catalog
    ) { prefs, directory ->
        directory.channels.filter { channel ->
            prefs.isFollowed(channel.channelId, channel.name) &&
                !prefs.isBlocked(channel.channelId) &&
                !prefs.isDisabled(channel.channelId)
        }.sortedBy { it.name.lowercase() }
    }

    suspend fun current(): IslamicAudioPreferences = flow.first()

    suspend fun update(transform: (IslamicAudioPreferences) -> IslamicAudioPreferences) =
        preferences.updateIslamicAudioPreferences(transform)

    suspend fun setCategoryEnabled(laneKey: String, enabled: Boolean) = update { prefs ->
        if (enabled) prefs.copy(
            enabledCategories = prefs.enabledCategories + laneKey,
            excludedCategories = prefs.excludedCategories - laneKey
        ) else prefs.copy(enabledCategories = prefs.enabledCategories - laneKey)
    }

    suspend fun setCategoryExcluded(laneKey: String, excluded: Boolean) = update { prefs ->
        if (excluded) prefs.copy(excludedCategories = prefs.excludedCategories + laneKey)
        else prefs.copy(excludedCategories = prefs.excludedCategories - laneKey)
    }

    suspend fun follow(channel: IslamicChannel, follow: Boolean) = update { prefs ->
        val id = channel.channelId
        val reciterSet = if (channel.categoryType == ChannelCategory.RECITER ||
            channel.categoryType == ChannelCategory.NASHEED
        ) {
            if (follow) prefs.followedReciters + channel.name else prefs.followedReciters - channel.name
        } else {
            prefs.followedReciters
        }
        val scholarSet = if (channel.categoryType == ChannelCategory.SCHOLAR) {
            if (follow) prefs.followedScholars + channel.name else prefs.followedScholars - channel.name
        } else {
            prefs.followedScholars
        }
        prefs.copy(
            followedChannels = if (follow) prefs.followedChannels + id else prefs.followedChannels - id,
            followedReciters = reciterSet,
            followedScholars = scholarSet,
            disabledChannels = if (follow) prefs.disabledChannels - id else prefs.disabledChannels,
            blockedChannels = if (follow) prefs.blockedChannels - id else prefs.blockedChannels
        )
    }

    suspend fun setChannelDisabled(channelId: String, disabled: Boolean) = update { prefs ->
        prefs.copy(
            disabledChannels = if (disabled) prefs.disabledChannels + channelId
            else prefs.disabledChannels - channelId
        )
    }

    suspend fun setChannelBlocked(channelId: String, blocked: Boolean) = update { prefs ->
        prefs.copy(
            blockedChannels = if (blocked) prefs.blockedChannels + channelId
            else prefs.blockedChannels - channelId,
            disabledChannels = if (blocked) prefs.disabledChannels - channelId
            else prefs.disabledChannels
        )
    }

    suspend fun setOnlyFollowed(enabled: Boolean) = update { it.copy(onlyFollowed = enabled) }

    suspend fun setIncludeOtherVerified(enabled: Boolean) =
        update { it.copy(includeOtherVerified = enabled) }

    suspend fun setIncludeNewDiscoveries(enabled: Boolean) =
        update { it.copy(includeNewDiscoveries = enabled) }

    suspend fun setHideUnverified(enabled: Boolean) = update { it.copy(hideUnverified = enabled) }

    suspend fun reset() = preferences.resetIslamicAudioPreferences()
}
