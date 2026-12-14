package com.sada.audio.content

import com.sada.audio.data.remote.innertube.InnerTubeApiClient
import com.sada.audio.domain.model.Track

/** Adapts the existing InnerTube client to the pure discovery engine. */
class InnerTubeDiscoverySource(
    private val client: InnerTubeApiClient
) : DiscoverySource {
    override suspend fun page(
        query: String,
        continuation: String?,
        languageCode: String
    ): Result<InnerTubeSearchPage> = client
        .searchPage(query, continuation, languageCode)
        .map { InnerTubeSearchPage(it.tracks, it.continuation) }
}

/**
 * Small in-memory cache for identical discovery pages. It does not cache verification:
 * gateway evaluation still runs on every read, so a suspension is honoured immediately.
 */
class CachingDiscoverySource(
    private val delegate: DiscoverySource,
    private val ttlMs: Long = 10 * 60 * 1_000L,
    private val clock: () -> Long = System::currentTimeMillis
) : DiscoverySource {

    private data class Entry(val page: InnerTubeSearchPage, val storedAt: Long)

    private val cache = LinkedHashMap<String, Entry>()

    override suspend fun page(
        query: String,
        continuation: String?,
        languageCode: String
    ): Result<InnerTubeSearchPage> {
        val key = "${languageCode.lowercase()}|${continuation.orEmpty()}|${query.trim().lowercase()}"
        val now = clock()
        synchronized(cache) {
            cache.entries.removeAll { now - it.value.storedAt > ttlMs }
            cache[key]?.let { return Result.success(it.page) }
        }

        val result = delegate.page(query, continuation, languageCode)
        result.getOrNull()?.let { page ->
            synchronized(cache) {
                if (cache.size >= MAX_ENTRIES) {
                    cache.keys.firstOrNull()?.let(cache::remove)
                }
                cache[key] = Entry(page, now)
            }
        }
        return result
    }

    private companion object {
        const val MAX_ENTRIES = 64
    }
}

/**
 * Search and browse built on the existing discovery client, wrapped by the content gateway.
 *
 * A category or language lane fans out into several provider queries, deduplicates by exact
 * video ID and then asks the gateway to partition the result. Only registry-approved exact
 * identities become playable. Unregistered results are advisory candidates at most.
 */
class SadaSearchRepository(
    private val discovery: DiscoverySource,
    private val gateway: IslamicContentGateway,
    private val registry: RegistryRepository,
    maxQueriesPerPage: Int = 3,
    private val suggestionSource: suspend (String) -> List<String> = { emptyList() },
    private val audioPreferences: IslamicAudioPreferencesRepository? = null,
    private val catalog: ChannelCatalogRepository? = null
) {

    private val engine = DiscoveryEngine(discovery, maxQueriesPerPage)

    data class Result(
        val query: String,
        val category: ContentCategory?,
        val local: List<Track>,
        val approved: List<Track>,
        val candidates: List<IslamicContentGateway.Candidate>,
        val blockedCount: Int,
        val offlineOnly: Boolean = false,
        val error: String? = null,
        val lane: DiscoveryLane? = null,
        val cursor: DiscoveryCursor? = null,
        val failedQueries: List<String> = emptyList()
    ) {
        val isEmpty: Boolean
            get() = local.isEmpty() && approved.isEmpty() && candidates.isEmpty()

        val hasMore: Boolean get() = cursor?.hasMore == true
    }

    suspend fun suggestions(query: String): List<String> =
        if (query.isBlank()) emptyList() else runCatching {
            suggestionSource(query.trim())
        }.getOrDefault(emptyList())

    /** Instant local matching against the verified registry. Works with no network. */
    fun local(query: String, category: ContentCategory?): List<Track> {
        val needle = query.trim().lowercase()
        return registry.approved(category)
            .filter { record ->
                needle.isEmpty() ||
                    record.title.lowercase().contains(needle) ||
                    record.creator.lowercase().contains(needle) ||
                    record.category.label.lowercase().contains(needle) ||
                    record.titleArabic?.contains(query.trim()) == true ||
                    record.channel?.lowercase()?.contains(needle) == true
            }
            .map(registry::toTrack)
    }

    suspend fun search(
        query: String,
        category: ContentCategory? = null,
        lane: DiscoveryLane? = null,
        cursor: DiscoveryCursor? = null
    ): Result {
        val clean = query.trim()
        val local = local(clean, category)
        val selectedLane = lane

        if (clean.isEmpty() && category == null && selectedLane == null) {
            return Result(
                query = clean,
                category = null,
                local = emptyList(),
                approved = emptyList(),
                candidates = emptyList(),
                blockedCount = 0
            )
        }

        val queries = buildQueries(clean, selectedLane, category)
        if (queries.isEmpty()) {
            return Result(clean, category, local, local, emptyList(), 0, lane = selectedLane)
        }

        val page = engine.discover(queries, cursor)

        // Load trust before evaluating so verified-channel uploads are not re-classified as
        // unknown simply because the app-scope catalog warm-up has not finished yet.
        catalog?.load()
        val verifiedIds = catalog?.verifiedChannelIds().orEmpty()
        if (verifiedIds.isNotEmpty()) gateway.updateVerifiedChannels(verifiedIds)
        val evaluation = gateway.evaluate(page.tracks, categoryHint = selectedLane?.category ?: category)

        val prefs = audioPreferences?.current()
        fun gate(tracks: List<Track>): List<Track> = if (prefs == null) {
            tracks.distinctBy { it.id }
        } else {
            AudioPreferenceFilter.rank(
                AudioPreferenceFilter.allowAll(tracks, prefs, verifiedIds),
                prefs,
                verifiedIds
            )
        }

        val filteredLocal = gate(local)
        val mergedApproved = gate(local + evaluation.approved)
            .filter { category == null || gateway.categoryOf(it) == category }

        val candidates = evaluation.candidates.filter {
            (category == null || it.classification.category == category) &&
                (prefs == null || !prefs.isBlocked(it.track.channelId))
        }

        val allFailed = page.tracks.isEmpty() && page.failedQueries.size >= queries.size
        return Result(
            query = clean,
            category = category ?: selectedLane?.category,
            local = filteredLocal,
            approved = mergedApproved,
            candidates = candidates,
            blockedCount = evaluation.blocked.size,
            offlineOnly = allFailed && filteredLocal.isNotEmpty(),
            error = if (allFailed) {
                if (filteredLocal.isEmpty()) "Could not reach the provider. Check your connection and try again."
                else null
            } else null,
            lane = selectedLane,
            cursor = page.cursor,
            failedQueries = page.failedQueries
        )
    }

    suspend fun discoverLane(lane: DiscoveryLane, cursor: DiscoveryCursor? = null): Result =
        search(query = "", category = lane.category, lane = lane, cursor = cursor)

    fun featured(category: ContentCategory, limit: Int = 6): List<Track> =
        registry.tracksFor(category).take(limit)

    fun recentlyAdded(limit: Int = 12): List<Track> =
        CatalogDiscovery.recentlyAdded(registry.records.value, limit).map(registry::toTrack)

    fun byLanguage(language: String, limit: Int = 12): List<Track> =
        CatalogDiscovery.byLanguage(registry.records.value, language, limit).map(registry::toTrack)

    fun popularCreators(limit: Int = 10): List<Pair<String, Int>> =
        CatalogDiscovery.popularCreators(registry.records.value, limit)

    fun trending(recentlyPlayedIds: List<String>, limit: Int = 12): List<Track> =
        CatalogDiscovery.trending(registry.records.value, recentlyPlayedIds, limit)
            .map(registry::toTrack)

    private fun buildQueries(
        query: String,
        lane: DiscoveryLane?,
        category: ContentCategory?
    ): List<DiscoveryQuery> {
        val categoryLanes = category
            ?.let { DiscoveryLane.forCategory(it) }
            .orEmpty()
        if (query.isBlank()) {
            val lanes = if (lane != null) listOf(lane) else categoryLanes
            return interleaveLaneQueries(lanes)
        }
        if (lane != null) {
            // The user's exact words come first, then the lane's strongest canonical queries.
            return (listOf(DiscoveryQuery(query, lane.language)) + lane.queries.take(2))
                .distinctBy { it.text.lowercase() }
        }
        if (categoryLanes.isNotEmpty()) {
            return (listOf(DiscoveryQuery(query, inferLanguage(query))) +
                interleaveLaneQueries(categoryLanes))
                .distinctBy { it.text.lowercase() }
        }
        return listOf(DiscoveryQuery(query, inferLanguage(query)))
    }

    /** One query from each lane, then the second from each, so LECTURE fans out fairly. */
    private fun interleaveLaneQueries(lanes: List<DiscoveryLane>): List<DiscoveryQuery> {
        if (lanes.isEmpty()) return emptyList()
        val depth = lanes.maxOf { it.queries.size }
        return (0 until depth).flatMap { index ->
            lanes.mapNotNull { it.queries.getOrNull(index) }
        }.distinctBy { it.text.lowercase() }
    }

    private fun inferLanguage(query: String): DiscoveryLanguage = when {
        query.any { it in '\u0600'..'\u06FF' } -> DiscoveryLanguage.ARABIC
        Regex("\\b(ka|ki|ke|hai|nahi|kya|bayan|naat|dua|surah)\\b")
            .containsMatchIn(query.lowercase()) -> DiscoveryLanguage.ROMAN_URDU
        else -> DiscoveryLanguage.ENGLISH
    }
}
