package com.sada.audio.content

import com.sada.audio.data.remote.innertube.InnerTubeApiClient
import com.sada.audio.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale

data class ChannelVideos(
    val channel: IslamicChannel,
    val latest: List<Track> = emptyList(),
    val popular: List<Track> = emptyList(),
    val continuation: String? = null,
    val fromCache: Boolean = false,
    val error: String? = null
) {
    val hasPopularWithViews: Boolean get() = popular.isNotEmpty()
}

data class ChannelVideosPage(
    val tracks: List<Track>,
    val continuation: String? = null
)

/**
 * Reads uploads from a verified channel through the existing InnerTube browse endpoint.
 *
 * "Popular" is never invented: it is only the subset of returned uploads that carried a real
 * provider view count, sorted by that count. If the provider returned no view counts, the
 * popular list is empty and the UI shows recent uploads instead.
 */
class ChannelContentRepository(
    private val client: InnerTubeApiClient,
    private val gateway: IslamicContentGateway,
    private val catalog: ChannelCatalogRepository,
    private val audioPreferences: IslamicAudioPreferencesRepository? = null
) {
    private data class Entry(
        val videos: ChannelVideos,
        val storedAt: Long
    )

    private val mutex = Mutex()
    private val cache = LinkedHashMap<String, Entry>()

    suspend fun load(channelId: String, force: Boolean = false): Result<ChannelVideos> =
        mutex.withLock {
            catalog.load()
            gateway.updateVerifiedChannels(catalog.verifiedChannelIds())
            val channel = catalog.channel(channelId)
                ?: return@withLock Result.failure(Exception("Unknown channel"))
            val now = System.currentTimeMillis()
            val cached = cache[channelId]
            if (!force && cached != null && now - cached.storedAt in 0..CACHE_TTL_MS) {
                return@withLock Result.success(
                    filtered(cached.videos).copy(fromCache = true)
                )
            }

            val page = withContext(Dispatchers.IO) {
                client.browseChannelVideos(channel.channelId, channel.name, InnerTubeApiClient.ChannelSort.LATEST)
            }
            page.fold(
                onSuccess = { raw ->
                    val videos = assemble(channel, raw.tracks, raw.continuation)
                    cache[channelId] = Entry(videos, now)
                    trimCache()
                    Result.success(filtered(videos))
                },
                onFailure = { failure ->
                    if (cached != null) {
                        Result.success(
                            filtered(cached.videos).copy(
                                fromCache = true,
                                error = "Showing the last channel page saved on this device."
                            )
                        )
                    } else {
                        Result.failure(failure)
                    }
                }
            )
        }

    /** Re-filters the page already in memory. No network call; null when nothing is cached. */
    suspend fun cached(channelId: String): ChannelVideos? = mutex.withLock {
        cache[channelId]?.let { entry ->
            filtered(entry.videos).copy(fromCache = true)
        }
    }

    suspend fun loadMore(channelId: String, continuation: String): Result<ChannelVideosPage> =
        withContext(Dispatchers.IO) {
            catalog.load()
            gateway.updateVerifiedChannels(catalog.verifiedChannelIds())
            val channel = catalog.channel(channelId)
                ?: return@withContext Result.failure(Exception("Unknown channel"))
            client.browseChannelVideos(
                channel.channelId,
                channel.name,
                InnerTubeApiClient.ChannelSort.LATEST,
                continuation
            ).map { raw ->
                val evaluated = applyPreferences(
                    gateway.evaluate(
                        raw.tracks.distinctBy { it.id },
                        categoryHint = channel.categoryType.contentCategory
                    ).approved
                )
                ChannelVideosPage(evaluated, raw.continuation)
            }
        }

    private suspend fun applyPreferences(tracks: List<Track>): List<Track> {
        val prefs = audioPreferences?.current() ?: return tracks
        // Channel pages stay in provider order: "Latest" is chronological and "Popular" is by
        // view count, so re-ranking followed items first here would misrepresent both.
        return AudioPreferenceFilter.allowAll(tracks, prefs, catalog.verifiedChannelIds())
    }

    private suspend fun filtered(videos: ChannelVideos): ChannelVideos {
        val latest = applyPreferences(videos.latest)
        val popular = applyPreferences(videos.popular)
        return videos.copy(latest = latest, popular = popular)
    }

    private suspend fun assemble(
        channel: IslamicChannel,
        raw: List<Track>,
        continuation: String?
    ): ChannelVideos {
        val allowed = gateway.evaluate(
            raw.distinctBy { it.id },
            categoryHint = channel.categoryType.contentCategory
        ).approved
        val popular = allowed
            .filter { (it.viewCount ?: 0L) > 0L }
            .sortedWith(compareByDescending<Track> { it.viewCount ?: 0L }.thenBy { it.title })
            .take(12)
        return ChannelVideos(
            channel = channel,
            latest = allowed,
            popular = popular,
            continuation = continuation
        )
    }

    private fun trimCache() {
        while (cache.size > MAX_CACHE) {
            cache.keys.firstOrNull()?.let(cache::remove)
        }
    }

    private companion object {
        const val CACHE_TTL_MS = 15 * 60 * 1_000L
        const val MAX_CACHE = 16
    }
}

data class FeaturedArtistState(
    val channel: IslamicChannel? = null,
    val recent: List<Track> = emptyList(),
    val popular: List<Track> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val fromCache: Boolean = false
)

/**
 * Small Home-facing adapter around the featured artist. The artist is the explicitly featured
 * entry in the verified catalog, not a search guess.
 */
class FeaturedArtistRepository(
    private val catalog: ChannelCatalogRepository,
    private val channelContent: ChannelContentRepository
) {
    private val _state = MutableStateFlow(FeaturedArtistState())
    val state: StateFlow<FeaturedArtistState> = _state.asStateFlow()

    private val mutex = Mutex()

    suspend fun load(force: Boolean = false) = mutex.withLock {
        val channel = catalog.featuredArtist()
        if (channel == null) {
            _state.value = FeaturedArtistState(loading = false, error = "Featured artist unavailable")
            return@withLock
        }
        if (!force && _state.value.channel?.channelId == channel.channelId &&
            _state.value.recent.isNotEmpty()
        ) {
            return@withLock
        }
        _state.value = _state.value.copy(channel = channel, loading = true, error = null)
        channelContent.load(channel.channelId, force).fold(
            onSuccess = { videos ->
                _state.value = FeaturedArtistState(
                    channel = channel,
                    recent = videos.latest,
                    popular = videos.popular.ifEmpty { videos.latest.take(10) },
                    loading = false,
                    error = videos.error,
                    fromCache = videos.fromCache
                )
            },
            onFailure = { failure ->
                _state.value = FeaturedArtistState(
                    channel = channel,
                    loading = false,
                    error = failure.message ?: "Could not load the featured artist"
                )
            }
        )
    }

    /**
     * Applies changed category/follow/block rules to the featured page already in memory,
     * without a provider request. A missing cache is fine: the next [load] fills it.
     */
    suspend fun reapplyPreferences() = mutex.withLock {
        val channel = _state.value.channel ?: return@withLock
        val videos = channelContent.cached(channel.channelId) ?: return@withLock
        _state.value = _state.value.copy(
            recent = videos.latest,
            popular = videos.popular.ifEmpty { videos.latest.take(10) }
        )
    }
}

data class GlobalSearchResult(
    val recordings: SadaSearchRepository.Result?,
    val channels: List<IslamicChannel> = emptyList(),
    val categories: List<ContentCategory> = emptyList()
) {
    val isEmpty: Boolean
        get() = (recordings?.isEmpty ?: true) && channels.isEmpty() && categories.isEmpty()
}

/**
 * One entry point for the global search screen: existing recording discovery plus verified
 * directory matches for reciters, scholars, channels and categories.
 */
class GlobalSearchRepository(
    private val searchRepository: SadaSearchRepository,
    private val catalog: ChannelCatalogRepository,
    private val audioPreferences: IslamicAudioPreferencesRepository
) {
    suspend fun search(
        query: String,
        category: ContentCategory? = null,
        lane: DiscoveryLane? = null,
        cursor: DiscoveryCursor? = null
    ): GlobalSearchResult {
        val prefs = audioPreferences.current()
        val channels = catalog.search(
            query = query,
            followedIds = prefs.followedChannels
        ).filter {
            !prefs.isBlocked(it.channelId) && !prefs.isDisabled(it.channelId)
        }.take(12)
        val categories = ContentCategory.entries.filter { entry ->
            val needle = query.trim().lowercase(Locale.ROOT)
            needle.isBlank() ||
                entry.label.lowercase(Locale.ROOT).contains(needle) ||
                entry.arabicLabel.contains(query.trim()) ||
                entry.urduLabel.contains(query.trim())
        }.take(4)
        val recordings = searchRepository.search(query, category, lane, cursor)
        return GlobalSearchResult(recordings, channels, categories)
    }

    suspend fun suggestions(query: String): List<String> =
        searchRepository.suggestions(query)
}
