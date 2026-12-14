package com.sada.audio.content

import com.sada.audio.data.preferences.SadaPreferences
import com.sada.audio.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class HomeRail(
    val key: String,
    val title: String,
    val subtitle: String,
    val tracks: List<Track>,
    val category: ContentCategory? = null
)

data class HomeFeed(
    val hero: List<Track> = emptyList(),
    val rails: List<HomeRail> = emptyList(),
    val updatedAtEpochMs: Long = 0L,
    val fromCache: Boolean = false,
    val loading: Boolean = true,
    val error: String? = null
) {
    val isEmpty: Boolean get() = hero.isEmpty() && rails.all { it.tracks.isEmpty() }
}

internal data class HomePlan(
    val key: String,
    val lane: DiscoveryLane,
    val query: DiscoveryQuery
)

/** Eight distinct discovery calls; one per sound family. */
internal val HOME_PLANS = listOf(
    HomePlan("naat", DiscoveryLane.NAAT, DiscoveryQuery("naat sharif", DiscoveryLanguage.URDU)),
    HomePlan(
        "nasheed_ar", DiscoveryLane.NASHEED_ARABIC,
        DiscoveryQuery("arabic nasheed", DiscoveryLanguage.ARABIC)
    ),
    HomePlan(
        "nasheed_ur", DiscoveryLane.NASHEED_URDU,
        DiscoveryQuery("urdu nasheed", DiscoveryLanguage.URDU)
    ),
    HomePlan("manqabat", DiscoveryLane.MANQABAT, DiscoveryQuery("manqabat", DiscoveryLanguage.URDU)),
    HomePlan(
        "bayan", DiscoveryLane.BAYAN,
        DiscoveryQuery("islamic bayan taqreer", DiscoveryLanguage.URDU)
    ),
    HomePlan(
        "lecture", DiscoveryLane.LECTURE,
        DiscoveryQuery("islamic lecture", DiscoveryLanguage.ENGLISH)
    ),
    HomePlan("quran", DiscoveryLane.QURAN, DiscoveryQuery("quran recitation", DiscoveryLanguage.ARABIC)),
    HomePlan("hamd", DiscoveryLane.HAMD, DiscoveryQuery("hamd o sana", DiscoveryLanguage.URDU)),
    HomePlan("durood", DiscoveryLane.DUROOD, DiscoveryQuery("durood sharif", DiscoveryLanguage.URDU)),
    HomePlan("dua", DiscoveryLane.DUA, DiscoveryQuery("dua qunoot", DiscoveryLanguage.ARABIC))
)

/**
 * Builds Home rails from already-ALLOWed lane results. Pure so the hero/section grouping can
 * be tested without Android, DataStore or a live provider.
 */
object HomeFeedAssembler {

    fun assemble(
        allowedByPlan: Map<String, List<Track>>,
        updatedAtEpochMs: Long = System.currentTimeMillis()
    ): HomeFeed {
        val byKey = allowedByPlan.mapValues { (_, tracks) ->
            tracks.distinctBy { it.id }
        }

        fun combine(keys: List<String>, limit: Int = 12): List<Track> =
            keys.flatMap { byKey[it].orEmpty() }
                .distinctBy { it.id }
                .take(limit)

        val hero = interleave(
            listOf("naat", "nasheed_ar", "nasheed_ur", "manqabat", "bayan", "quran", "hamd")
                .map { byKey[it].orEmpty() }
        ).distinctBy { it.id }.take(8)

        val all = HOME_PLANS.flatMap { byKey[it.key].orEmpty() }.distinctBy { it.id }
        val railSpecs = listOf(
            HomeRail(
                "naat", "Popular Naat Discoveries",
                "Naat and naat sharif found through live discovery.",
                combine(listOf("naat")), ContentCategory.NAAT
            ),
            HomeRail(
                "nasheed", "Popular Nasheeds",
                "Arabic and Urdu nasheed discoveries.",
                combine(listOf("nasheed_ar", "nasheed_ur")), ContentCategory.NASHEED
            ),
            HomeRail(
                "arabic_nasheed", "Arabic Nasheeds",
                "Unfamiliar Arabic nasheeds are welcome when the metadata is clear.",
                combine(listOf("nasheed_ar")), ContentCategory.NASHEED
            ),
            HomeRail(
                "manqabat", "Manqabat Collection",
                "Manqabat and qasida discoveries.",
                combine(listOf("manqabat")), ContentCategory.MANQABAT
            ),
            HomeRail(
                "bayan", "Islamic Bayan & Taqreer",
                "Spoken Islamic reminders, bayan and taqreer.",
                combine(listOf("bayan", "lecture")), ContentCategory.LECTURE
            ),
            HomeRail(
                "quran", "Quran Recitations",
                "Quran recitation and tilawat discoveries.",
                combine(listOf("quran")), ContentCategory.QURAN
            ),
            HomeRail(
                "hamd_durood", "Hamd & Durood",
                "Hamd, durood, salam and dhikr discoveries.",
                combine(listOf("hamd", "durood", "dua")), null
            ),
            HomeRail(
                "recent", "Recently Discovered",
                "Newly returned discovery results that passed the metadata filter.",
                all.take(16), null
            )
        ).filter { it.tracks.isNotEmpty() }

        return HomeFeed(
            hero = hero,
            rails = railSpecs,
            updatedAtEpochMs = updatedAtEpochMs,
            fromCache = false,
            loading = false
        )
    }

    private fun interleave(lists: List<List<Track>>): List<Track> {
        val depth = lists.maxOfOrNull { it.size } ?: 0
        return (0 until depth).flatMap { index ->
            lists.mapNotNull { it.getOrNull(index) }
        }
    }
}

@Serializable
private data class CachedTrack(
    val id: String,
    val title: String,
    val artist: String,
    val durationSeconds: Long = 0,
    val artworkUrl: String = "",
    val channel: String? = null,
    val channelId: String? = null,
    val description: String? = null,
    val language: String? = null,
    val tags: List<String> = emptyList(),
    val categoryMetadata: String? = null,
    val categoryKey: String? = null,
    val publishedText: String? = null,
    val viewCount: Long? = null
) {
    fun toTrack(): Track = Track(
        id = id,
        title = title,
        artist = artist,
        durationSeconds = durationSeconds,
        artworkUrl = artworkUrl,
        channel = channel,
        channelId = channelId,
        description = description,
        language = language,
        tags = tags,
        categoryMetadata = categoryMetadata,
        categoryKey = categoryKey,
        publishedText = publishedText,
        viewCount = viewCount
    )

    companion object {
        fun from(track: Track): CachedTrack = CachedTrack(
            id = track.id,
            title = track.title,
            artist = track.artist,
            durationSeconds = track.durationSeconds,
            artworkUrl = track.artworkUrl,
            channel = track.channel,
            channelId = track.channelId,
            description = track.description,
            language = track.language,
            tags = track.tags,
            categoryMetadata = track.categoryMetadata,
            categoryKey = track.categoryKey,
            publishedText = track.publishedText,
            viewCount = track.viewCount
        )
    }
}

@Serializable
private data class CachedRail(
    val key: String,
    val title: String,
    val subtitle: String,
    val categoryKey: String? = null,
    val tracks: List<CachedTrack> = emptyList()
)

@Serializable
private data class CachedHomeFeed(
    val version: Int = 1,
    val updatedAtEpochMs: Long = 0L,
    val hero: List<CachedTrack> = emptyList(),
    val rails: List<CachedRail> = emptyList()
)

object HomeFeedCacheCodec {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(feed: HomeFeed): String = json.encodeToString(
        CachedHomeFeed(
            updatedAtEpochMs = feed.updatedAtEpochMs,
            hero = feed.hero.map(CachedTrack::from),
            rails = feed.rails.map { rail ->
                CachedRail(
                    key = rail.key,
                    title = rail.title,
                    subtitle = rail.subtitle,
                    categoryKey = rail.category?.key,
                    tracks = rail.tracks.map(CachedTrack::from)
                )
            }
        )
    )

    fun decode(raw: String?): HomeFeed? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val cached = json.decodeFromString<CachedHomeFeed>(raw)
            if (cached.version != 1 || cached.hero.isEmpty()) return null
            HomeFeed(
                hero = cached.hero.map { it.toTrack() },
                rails = cached.rails.map { rail ->
                    HomeRail(
                        key = rail.key,
                        title = rail.title,
                        subtitle = rail.subtitle,
                        tracks = rail.tracks.map { it.toTrack() },
                        category = ContentCategory.fromKey(rail.categoryKey)
                    )
                },
                updatedAtEpochMs = cached.updatedAtEpochMs,
                fromCache = true,
                loading = false
            )
        }.getOrNull()
    }
}

/**
 * Dynamic Home feed with a metadata-only disk cache.
 *
 * Only results that the gateway marked ALLOW reach the hero or a rail. The cache is used
 * immediately for startup/offline, then refreshed at most every 30 minutes. No view count or
 * popularity number is invented; sections describe discoveries, not rankings.
 */
class HomeDiscoveryRepository(
    private val discovery: DiscoverySource,
    private val gateway: IslamicContentGateway,
    private val preferences: SadaPreferences,
    private val audioPreferences: IslamicAudioPreferencesRepository,
    private val catalog: ChannelCatalogRepository
) {

    private val mutex = Mutex()
    private val _feed = MutableStateFlow(HomeFeed())
    val feed: StateFlow<HomeFeed> = _feed.asStateFlow()

    /** Unfiltered assembled feed, so a preference change can be re-applied without refetching. */
    private var rawFeed: HomeFeed = HomeFeed()
    private var cacheLoaded = false

    suspend fun load(force: Boolean = false) = mutex.withLock {
        if (!cacheLoaded) {
            cacheLoaded = true
            HomeFeedCacheCodec.decode(preferences.homeFeedCache.first())?.let { cached ->
                rawFeed = cached
                _feed.value = applyPreferences(cached)
            }
        }

        // Freshness is judged on the unfiltered feed: a strict preference filter can empty the
        // visible hero while the underlying discovery data is still perfectly good.
        val fresh = rawFeed.hero.isNotEmpty() &&
            System.currentTimeMillis() - rawFeed.updatedAtEpochMs in 0..REFRESH_INTERVAL_MS
        if (!force && fresh) return@withLock

        refreshLocked(rawFeed)
    }

    suspend fun refresh() = mutex.withLock {
        refreshLocked(rawFeed)
    }

    /** Re-applies category/follow filters to the last assembled feed, without a network call. */
    suspend fun reapplyPreferences() = mutex.withLock {
        if (!cacheLoaded) {
            cacheLoaded = true
            HomeFeedCacheCodec.decode(preferences.homeFeedCache.first())?.let { cached ->
                rawFeed = cached
            }
        }
        if (rawFeed.hero.isNotEmpty()) {
            _feed.value = applyPreferences(rawFeed)
        }
    }

    private suspend fun refreshLocked(previous: HomeFeed) {
        catalog.load()
        // Make sure gateway trust is populated even if the application-scope warm-up is still
        // running; otherwise the first Home pass could under-trust verified channels.
        gateway.updateVerifiedChannels(catalog.verifiedChannelIds())
        _feed.value = applyPreferences(previous).copy(
            loading = previous.hero.isEmpty(),
            error = null
        )
        val allowed = LinkedHashMap<String, List<Track>>()
        var failures = 0
        val audioPrefs = audioPreferences.current()
        val verifiedIds = catalog.verifiedChannelIds()

        // Small waves keep first paint reasonably fast without bursting the provider.
        for (chunk in HOME_PLANS.chunked(3)) {
            coroutineScope {
                chunk.map { plan ->
                    async(Dispatchers.IO) {
                        val result = discovery.page(plan.query.text, null, plan.query.language.code)
                        plan to result
                    }
                }.awaitAll().forEach { (plan, result) ->
                    result.fold(
                        onSuccess = { page ->
                            val normalized = DiscoveryMerge.merge(listOf(page.tracks))
                            val approvedTracks = gateway.evaluate(
                                normalized,
                                categoryHint = plan.lane.category
                            ).approved
                            allowed[plan.key] = AudioPreferenceFilter.rank(
                                AudioPreferenceFilter.allowAll(
                                    approvedTracks,
                                    audioPrefs,
                                    verifiedIds
                                ),
                                audioPrefs,
                                verifiedIds
                            )
                        },
                        onFailure = { failures++ }
                    )
                }
            }
        }

        val assembled = HomeFeedAssembler.assemble(allowed)
        if (assembled.hero.isEmpty() && previous.hero.isNotEmpty()) {
            _feed.value = applyPreferences(previous).copy(
                loading = false,
                fromCache = true,
                error = "Could not refresh discoveries. Showing cached results."
            )
            return
        }
        if (assembled.hero.isEmpty()) {
            _feed.value = applyPreferences(previous).copy(
                loading = false,
                error = if (failures > 0) {
                    "Could not reach discovery. Check your connection and try again."
                } else {
                    "No clear Islamic audio discoveries yet. Try again shortly."
                }
            )
            return
        }

        rawFeed = assembled
        _feed.value = applyPreferences(assembled)
        preferences.setHomeFeedCache(HomeFeedCacheCodec.encode(assembled))
    }

    private suspend fun applyPreferences(feed: HomeFeed): HomeFeed {
        catalog.load()
        val audioPrefs = audioPreferences.current()
        val verifiedIds = catalog.verifiedChannelIds()
        val hero = AudioPreferenceFilter.allowAll(feed.hero, audioPrefs, verifiedIds)
        val rails = feed.rails.mapNotNull { rail ->
            val tracks = AudioPreferenceFilter.rank(
                AudioPreferenceFilter.allowAll(rail.tracks, audioPrefs, verifiedIds),
                audioPrefs,
                verifiedIds
            )
            if (tracks.isEmpty()) null else rail.copy(tracks = tracks)
        }
        return feed.copy(hero = hero, rails = rails)
    }

    private companion object {
        const val REFRESH_INTERVAL_MS = 30 * 60 * 1_000L
    }
}