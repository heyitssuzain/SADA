package com.sada.audio.data.remote.innertube

import android.util.Log
import com.sada.audio.data.artwork.ArtworkThumbnail
import com.sada.audio.data.artwork.ArtworkUrlResolver
import com.sada.audio.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * YouTube Music search / suggestion client.
 *
 * IMPORTANT: this client only performs *search*. Stream extraction lives in
 * `com.sada.audio.data.remote.innertube.YouTubeAudioResolver`: the anonymous web player no
 * longer exposes direct URLs (SABR-only), but the ANDROID/IOS player endpoints called with
 * the `params=2AMB` testsuite flag still return ordinary signed `googlevideo.com` URLs.
 */
class InnerTubeApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /**
     * One page of provider results. `continuation` is the opaque token returned with the
     * previous page; when present the endpoint is asked for the next page instead of a fresh
     * query. The language hint controls the provider UI/content language only.
     */
    data class SearchPage(
        val tracks: List<Track>,
        val continuation: String? = null
    )

    suspend fun search(query: String): Result<List<Track>> =
        searchPage(query).map { it.tracks }

    suspend fun searchPage(
        query: String,
        continuation: String? = null,
        languageCode: String = "en"
    ): Result<SearchPage> = withContext(Dispatchers.IO) {
        if (query.isBlank() && continuation.isNullOrBlank()) {
            return@withContext Result.success(SearchPage(emptyList()))
        }

        try {
            val url = "https://music.youtube.com/youtubei/v1/search?prettyPrint=false"
            val requestBodyJson = JSONObject().apply {
                put("context", JSONObject().apply {
                    put("client", JSONObject().apply {
                        put("clientName", "WEB_REMIX")
                        put("clientVersion", "1.20241113.01.00")
                        put("hl", providerLanguage(languageCode))
                        put("gl", providerRegion(languageCode))
                    })
                })
                if (!continuation.isNullOrBlank()) {
                    put("continuation", continuation)
                } else {
                    put("query", query)
                    // Filter for songs/videos.
                    put("params", "Eg-KAQwIARAAGAAgACgAMABqChAEEAMQCRAFEAo=")
                }
            }

            val request = Request.Builder()
                .url(url)
                .post(requestBodyJson.toString().toRequestBody(jsonMediaType))
                .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .addHeader("Referer", "https://music.youtube.com/")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext if (continuation.isNullOrBlank()) {
                        searchFallbackPage(query, null, languageCode)
                    } else {
                        Result.failure(Exception("Search page failed with HTTP ${response.code}"))
                    }
                }

                val bodyString = response.body?.string()
                    ?: return@withContext Result.success(SearchPage(emptyList()))
                val root = runCatching { JSONObject(bodyString) }.getOrNull()
                    ?: return@withContext Result.success(SearchPage(emptyList()))

                val tracks = if (continuation.isNullOrBlank()) {
                    // Preserve the existing, field-tested initial parser.
                    SearchRanking.rank(query, parseSearchResponse(bodyString))
                } else {
                    // Continuation payloads use a different envelope; a typed walker is more
                    // robust than guessing one shelf shape.
                    collectMusicTracks(root)
                }
                val page = SearchPage(tracks, findAnyContinuationToken(root))

                if (page.tracks.isNotEmpty() || !continuation.isNullOrBlank()) {
                    Result.success(page)
                } else {
                    searchFallbackPage(query, null, languageCode)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Primary InnerTube search failed, trying fallback: ${e.message}")
            if (continuation.isNullOrBlank()) {
                searchFallbackPage(query, null, languageCode)
            } else {
                Result.failure(e)
            }
        }
    }

    private suspend fun searchFallbackPage(
        query: String,
        continuation: String?,
        languageCode: String
    ): Result<SearchPage> = withContext(Dispatchers.IO) {
        try {
            val url = "https://www.youtube.com/youtubei/v1/search?prettyPrint=false"
            val requestBodyJson = JSONObject().apply {
                put("context", JSONObject().apply {
                    put("client", JSONObject().apply {
                        put("clientName", "WEB")
                        put("clientVersion", "2.20241113.00.00")
                        put("hl", providerLanguage(languageCode))
                        put("gl", providerRegion(languageCode))
                    })
                })
                if (!continuation.isNullOrBlank()) {
                    put("continuation", continuation)
                } else {
                    put("query", "$query music audio")
                }
            }

            val request = Request.Builder()
                .url(url)
                .post(requestBodyJson.toString().toRequestBody(jsonMediaType))
                .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("Search failed with HTTP ${response.code}"))
                }
                val bodyString = response.body?.string()
                    ?: return@withContext Result.success(SearchPage(emptyList()))
                val root = runCatching { JSONObject(bodyString) }.getOrNull()
                    ?: return@withContext Result.success(SearchPage(emptyList()))
                val tracks = if (continuation.isNullOrBlank()) {
                    SearchRanking.rank(query, parseGeneralYouTubeSearch(bodyString))
                } else {
                    collectGeneralYouTubeTracks(root)
                }
                Result.success(SearchPage(tracks, findAnyContinuationToken(root)))
            }
        } catch (e: Exception) {
            Log.e(TAG, "All search attempts failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun providerLanguage(code: String): String = when (code.lowercase()) {
        "ar" -> "ar"
        "ur" -> "ur"
        "hi" -> "hi"
        else -> "en"
    }

    private fun providerRegion(code: String): String = when (code.lowercase()) {
        "ar" -> "SA"
        "ur" -> "PK"
        "hi" -> "IN"
        else -> "US"
    }

    /**
     * Walks a response generically for music list items and continuation tokens. This is used
     * for continuation payloads, whose envelope differs from an initial search response.
     */
    private fun collectMusicTracks(root: JSONObject): List<Track> {
        val byId = LinkedHashMap<String, Track>()
        fun walk(value: Any?) {
            when (value) {
                is JSONObject -> {
                    value.optJSONObject("musicResponsiveListItemRenderer")?.let { item ->
                        parseMusicResponsiveListItem(item)?.let { track ->
                            byId.putIfAbsent(track.id, track)
                        }
                    }
                    for (key in value.keys()) walk(value.opt(key))
                }
                is JSONArray -> for (i in 0 until value.length()) walk(value.opt(i))
            }
        }
        walk(root)
        return byId.values.toList()
    }

    private fun collectGeneralYouTubeTracks(root: JSONObject): List<Track> {
        val byId = LinkedHashMap<String, Track>()
        fun walk(value: Any?) {
            when (value) {
                is JSONObject -> {
                    value.optJSONObject("videoRenderer")?.let { renderer ->
                        parseVideoRenderer(renderer)?.let { track ->
                            byId.putIfAbsent(track.id, track)
                        }
                    }
                    for (key in value.keys()) walk(value.opt(key))
                }
                is JSONArray -> for (i in 0 until value.length()) walk(value.opt(i))
            }
        }
        walk(root)
        return byId.values.toList()
    }

    /** Finds the first continuation token anywhere in a response envelope. */
    private fun findAnyContinuationToken(root: JSONObject): String? {
        var found: String? = null
        fun walk(value: Any?) {
            if (found != null) return
            when (value) {
                is JSONObject -> {
                    val next = value.optJSONObject("nextContinuationData")
                        ?.optString("continuation")
                        ?.takeIf { it.isNotBlank() }
                    if (next != null) {
                        found = next
                        return
                    }
                    val command = value.optJSONObject("continuationCommand")
                        ?.optString("token")
                        ?.takeIf { it.isNotBlank() }
                    if (command != null) {
                        found = command
                        return
                    }
                    for (key in value.keys()) walk(value.opt(key))
                }
                is JSONArray -> for (i in 0 until value.length()) walk(value.opt(i))
            }
        }
        walk(root)
        return found
    }

    suspend fun getSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        try {
            val encoded = java.net.URLEncoder.encode(query, "UTF-8")
            val url = "https://suggestqueries-clients6.youtube.com/complete/search?client=youtube&ds=yt&q=$encoded"
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string() ?: return@withContext emptyList()
                // Format: window.google.ac.h(["query",[["sug1",...],["sug2",...]]])
                val startIndex = body.indexOf("[[")
                val endIndex = body.lastIndexOf("]]")
                if (startIndex != -1 && endIndex != -1) {
                    val arrayJson = JSONArray(body.substring(startIndex, endIndex + 2))
                    val list = mutableListOf<String>()
                    for (i in 0 until minOf(arrayJson.length(), 8)) {
                        val item = arrayJson.optJSONArray(i)
                        val suggestion = item?.optString(0)
                        if (!suggestion.isNullOrBlank()) {
                            list.add(suggestion)
                        }
                    }
                    return@withContext list
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Suggestions error: ${e.message}")
        }
        emptyList()
    }

    private fun parseSearchResponse(jsonString: String): List<Track> {
        val tracks = mutableListOf<Track>()
        try {
            val root = JSONObject(jsonString)
            val contents = root.optJSONObject("contents")
                ?.optJSONObject("tabbedSearchResultsRenderer")
                ?.optJSONArray("tabs")
                ?.optJSONObject(0)
                ?.optJSONObject("tabRenderer")
                ?.optJSONObject("content")
                ?.optJSONObject("sectionListRenderer")
                ?.optJSONArray("contents") ?: return emptyList()

            for (i in 0 until contents.length()) {
                val section = contents.optJSONObject(i) ?: continue
                val shelf = section.optJSONObject("musicShelfRenderer")
                    ?: section.optJSONObject("musicCardShelfRenderer") ?: continue

                val items = shelf.optJSONArray("contents") ?: continue
                for (j in 0 until items.length()) {
                    val item = items.optJSONObject(j) ?: continue
                    val listItem = item.optJSONObject("musicResponsiveListItemRenderer") ?: continue

                    val track = parseMusicResponsiveListItem(listItem)
                    if (track != null && tracks.none { it.id == track.id }) {
                        tracks.add(track)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing search response: ${e.message}")
        }
        return tracks
    }

    private fun parseMusicResponsiveListItem(item: JSONObject): Track? {
        try {
            val flexColumns = item.optJSONArray("flexColumns") ?: return null
            if (flexColumns.length() == 0) return null

            // Title
            val titleCol = flexColumns.optJSONObject(0)
                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                ?.optJSONObject("text")
                ?.optJSONArray("runs") ?: return null

            val title = titleCol.optJSONObject(0)?.optString("text") ?: return null

            // Video ID
            val navEndpoint = titleCol.optJSONObject(0)?.optJSONObject("navigationEndpoint")
            var videoId = navEndpoint?.optJSONObject("watchEndpoint")?.optString("videoId")
            if (videoId.isNullOrBlank()) {
                videoId = item.optJSONObject("playlistItemData")?.optString("videoId")
            }
            if (videoId.isNullOrBlank()) return null

            // Artist, stable channel identity and Duration
            var artist = "Unknown Artist"
            var channelId: String? = null
            var durationSeconds = 0L

            if (flexColumns.length() > 1) {
                val subCol = flexColumns.optJSONObject(1)
                    ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                    ?.optJSONObject("text")
                    ?.optJSONArray("runs")

                if (subCol != null && subCol.length() > 0) {
                    val artistCandidate = subCol.optJSONObject(0)?.optString("text")
                    if (!artistCandidate.isNullOrBlank()) {
                        artist = artistCandidate
                    }
                    channelId = browseIdOf(subCol.optJSONObject(0))

                    // Check last run for duration (e.g., "3:45")
                    val lastRun = subCol.optJSONObject(subCol.length() - 1)?.optString("text") ?: ""
                    durationSeconds = parseDurationToSeconds(lastRun)
                }
            }

            // Thumbnail: choose the largest advertised image, then normalise it. The old
            // parser used the last array entry, which is not guaranteed to be the biggest.
            val thumbnails = item.optJSONObject("thumbnail")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
            val chosen = ArtworkUrlResolver.chooseLargest(parseThumbnails(thumbnails))
            val artworkUrl = ArtworkUrlResolver.bestUrl(videoId, chosen)

            return Track(
                id = videoId,
                title = title,
                artist = artist,
                durationSeconds = durationSeconds,
                artworkUrl = artworkUrl,
                channel = artist,
                channelId = channelId
            )
        } catch (e: Exception) {
            return null
        }
    }

    private fun browseIdOf(run: JSONObject?): String? {
        if (run == null) return null
        val endpoint = run.optJSONObject("navigationEndpoint")
            ?: run.optJSONObject("navigationEndpoint")
        return endpoint?.optJSONObject("browseEndpoint")
            ?.optString("browseId")
            ?.takeIf { it.startsWith("UC") }
    }

    private fun parseGeneralYouTubeSearch(jsonString: String): List<Track> {
        val tracks = mutableListOf<Track>()
        try {
            val root = JSONObject(jsonString)
            val primaryContents = root.optJSONObject("contents")
                ?.optJSONObject("twoColumnSearchResultsRenderer")
                ?.optJSONObject("primaryContents")
                ?.optJSONObject("sectionListRenderer")
                ?.optJSONArray("contents") ?: return emptyList()

            for (i in 0 until primaryContents.length()) {
                val section = primaryContents.optJSONObject(i) ?: continue
                val itemSection = section.optJSONObject("itemSectionRenderer") ?: continue
                val contents = itemSection.optJSONArray("contents") ?: continue

                for (j in 0 until contents.length()) {
                    val item = contents.optJSONObject(j) ?: continue
                    val videoRenderer = item.optJSONObject("videoRenderer") ?: continue
                    val track = parseVideoRenderer(videoRenderer) ?: continue
                    if (tracks.none { it.id == track.id }) {
                        tracks.add(track)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in general YouTube search parse: ${e.message}")
        }
        return tracks
    }

    /**
     * Fetches a YouTube Music playlist by browseId (VL<playlistId>).
     * Returns video IDs in order, with title, artist, duration, and best artwork.
     *
     * Uses the same key-less WEB_REMIX browse endpoint as [search]. Continuation pages
     * are followed until the response stops returning a token, with a hard cap so a
     * malformed server response cannot loop forever.
     */
    suspend fun browsePlaylist(playlistId: String): Result<List<Track>> = withContext(Dispatchers.IO) {
        val cleanId = playlistId.trim()
        if (cleanId.isBlank()) return@withContext Result.failure(Exception("Empty playlist id"))
        val browseId = if (cleanId.startsWith("VL")) cleanId else "VL$cleanId"

        try {
            val allTracks = mutableListOf<Track>()
            var cursor: String? = null
            var page = 0

            while (page < MAX_PLAYLIST_PAGES) {
                val requestBodyJson = JSONObject().apply {
                    put("context", JSONObject().apply {
                        put("client", JSONObject().apply {
                            put("clientName", "WEB_REMIX")
                            put("clientVersion", "1.20241113.01.00")
                            put("hl", "en")
                            put("gl", "US")
                        })
                    })
                    put("browseId", browseId)
                    cursor?.let { put("continuation", it) }
                }

                val request = Request.Builder()
                    .url("https://music.youtube.com/youtubei/v1/browse?prettyPrint=false")
                    .post(requestBodyJson.toString().toRequestBody(jsonMediaType))
                    .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .addHeader("Referer", "https://music.youtube.com/")
                    .build()

                val next = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            Exception("Playlist browse failed: HTTP ${response.code}")
                        )
                    }
                    val json = response.body?.string()
                        ?: return@withContext Result.failure(Exception("Empty playlist response"))
                    val parsed = parsePlaylistBrowseResponse(JSONObject(json))
                    allTracks.addAll(parsed.first)
                    parsed.second
                }

                page++
                if (next.isNullOrBlank()) break
                cursor = next
            }

            if (allTracks.isEmpty()) {
                Result.failure(Exception("This playlist has no playable songs"))
            } else {
                Result.success(allTracks)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Playlist browse failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Parses both the first browse response and continuation responses.
     *
     * Initial:     contents.*BrowseResultsRenderer.tabs[].tabRenderer.content
     *              .sectionListRenderer.contents[].musicPlaylistShelfRenderer
     * Continuation: continuationContents.musicPlaylistShelfContinuation
     *
     * The shelf may also be `musicShelfRenderer` on older responses, and the browse
     * results renderer may be `twoColumnBrowseResultsRenderer` or
     * `singleColumnBrowseResultsRenderer`.
     */
    private fun parsePlaylistBrowseResponse(root: JSONObject): Pair<List<Track>, String?> {
        val tracks = mutableListOf<Track>()
        var nextCursor: String? = null

        try {
            // ---- Continuation response ----
            val continuation = root.optJSONObject("continuationContents")
                ?.optJSONObject("musicPlaylistShelfContinuation")
                ?: root.optJSONObject("continuationContents")
                    ?.optJSONObject("musicShelfContinuation")

            if (continuation != null) {
                collectShelfTracks(continuation, tracks)
                nextCursor = findContinuationToken(continuation)
                return tracks to nextCursor
            }

            // ---- Initial browse response ----
            val contents = root.optJSONObject("contents") ?: return tracks to null
            val browseResults = contents.optJSONObject("twoColumnBrowseResultsRenderer")
                ?: contents.optJSONObject("singleColumnBrowseResultsRenderer")
                ?: return tracks to null
            val tabs = browseResults.optJSONArray("tabs") ?: return tracks to null

            for (i in 0 until tabs.length()) {
                val tabRenderer = tabs.optJSONObject(i)?.optJSONObject("tabRenderer") ?: continue
                val sectionList = tabRenderer.optJSONObject("content")
                    ?.optJSONObject("sectionListRenderer") ?: continue
                val sections = sectionList.optJSONArray("contents") ?: continue

                for (j in 0 until sections.length()) {
                    val section = sections.optJSONObject(j) ?: continue
                    val shelf = section.optJSONObject("musicPlaylistShelfRenderer")
                        ?: section.optJSONObject("musicShelfRenderer") ?: continue
                    collectShelfTracks(shelf, tracks)
                    if (nextCursor == null) {
                        nextCursor = findContinuationToken(shelf)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing playlist browse: ${e.message}")
        }
        return tracks to nextCursor
    }

    private fun collectShelfTracks(shelf: JSONObject, out: MutableList<Track>) {
        val contents = shelf.optJSONArray("contents") ?: return
        for (k in 0 until contents.length()) {
            val listItem = contents.optJSONObject(k)
                ?.optJSONObject("musicResponsiveListItemRenderer") ?: continue
            parseMusicResponsiveListItem(listItem)?.let { track ->
                // Playlist responses can repeat a video when it appears in multiple
                // shelves; keep the first occurrence to preserve order.
                if (out.none { it.id == track.id }) out.add(track)
            }
        }
    }

    private fun findContinuationToken(shelf: JSONObject): String? {
        val continuations = shelf.optJSONArray("continuations") ?: return null
        for (i in 0 until continuations.length()) {
            val data = continuations.optJSONObject(i)
                ?.optJSONObject("nextContinuationData") ?: continue
            val token = data.optString("continuation")
            if (token.isNotBlank()) return token
        }
        return null
    }

    data class ChannelPage(
        val tracks: List<Track>,
        val continuation: String? = null
    )

    enum class ChannelSort(val token: String?) {
        /** Provider "Latest" order for the channel's own videos tab. */
        LATEST("EgZ2aWRlb3PyBgQKAjoA"),

        /** Provider videos tab (mixed shelves); used as a fallback when sort changes. */
        VIDEOS("EgZ2aWRlb3M%3D")
    }

    /**
     * Reads a verified channel's own uploads through the same key-less InnerTube endpoint used
     * for search. The channel id is the stable identity; no result from another channel is
     * accepted into the returned page.
     */
    suspend fun browseChannelVideos(
        channelId: String,
        channelName: String,
        sort: ChannelSort = ChannelSort.LATEST,
        continuation: String? = null
    ): Result<ChannelPage> = withContext(Dispatchers.IO) {
        val cleanId = channelId.trim()
        if (!cleanId.startsWith("UC")) {
            return@withContext Result.failure(Exception("Invalid channel id"))
        }
        try {
            val requestBodyJson = JSONObject().apply {
                put("context", JSONObject().apply {
                    put("client", JSONObject().apply {
                        put("clientName", "WEB")
                        put("clientVersion", "2.20241113.00.00")
                        put("hl", "en")
                        put("gl", "US")
                    })
                })
                put("browseId", cleanId)
                if (!continuation.isNullOrBlank()) {
                    put("continuation", continuation)
                } else {
                    sort.token?.let { put("params", it) }
                }
            }
            val request = Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/browse?prettyPrint=false")
                .post(requestBodyJson.toString().toRequestBody(jsonMediaType))
                .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .addHeader("Referer", "https://www.youtube.com/")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        Exception("Channel browse failed with HTTP ${response.code}")
                    )
                }
                val body = response.body?.string()
                    ?: return@withContext Result.failure(Exception("Empty channel response"))
                val root = runCatching { JSONObject(body) }.getOrNull()
                    ?: return@withContext Result.failure(Exception("Unreadable channel response"))
                val tracks = parseChannelLockups(root, cleanId, channelName)
                Result.success(ChannelPage(tracks, findChannelContinuation(root)))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Channel browse failed: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * The current web surface returns `lockupViewModel` items for channel uploads. Older
     * responses still use `videoRenderer`; both are accepted and deduplicated by exact id.
     */
    private fun parseChannelLockups(
        root: JSONObject,
        channelId: String,
        channelName: String
    ): List<Track> {
        val found = LinkedHashMap<String, Track>()
        fun walk(value: Any?) {
            when (value) {
                is JSONObject -> {
                    value.optJSONObject("lockupViewModel")?.let { lockup ->
                        parseLockup(lockup, channelId, channelName)?.let { track ->
                            found.putIfAbsent(track.id, track)
                        }
                    }
                    value.optJSONObject("videoRenderer")?.let { renderer ->
                        parseVideoRenderer(renderer)?.let { track ->
                            if (track.channelId == null || track.channelId == channelId) {
                                found.putIfAbsent(
                                    track.id,
                                    track.copy(channelId = channelId, channel = channelName, artist = channelName)
                                )
                            }
                        }
                    }
                    for (key in value.keys()) walk(value.opt(key))
                }
                is JSONArray -> for (i in 0 until value.length()) walk(value.opt(i))
            }
        }
        walk(root)
        return found.values.toList()
    }

    private fun parseLockup(
        lockup: JSONObject,
        channelId: String,
        channelName: String
    ): Track? {
        if (lockup.optString("contentType") != "LOCKUP_CONTENT_TYPE_VIDEO") return null
        val videoId = lockup.optString("contentId").takeIf { it.isNotBlank() } ?: return null
        val metadata = lockup.optJSONObject("metadata")
            ?.optJSONObject("lockupMetadataViewModel") ?: return null
        val title = metadata.optJSONObject("title")?.optString("content")
            ?.takeIf { it.isNotBlank() } ?: return null

        var viewCount: Long? = null
        var published: String? = null
        val rows = metadata.optJSONObject("metadata")?.optJSONObject("contentMetadataViewModel")
            ?.optJSONArray("metadataRows")
        if (rows != null) {
            for (i in 0 until rows.length()) {
                val parts = rows.optJSONObject(i)?.optJSONArray("metadataParts") ?: continue
                for (j in 0 until parts.length()) {
                    val text = parts.optJSONObject(j)?.optJSONObject("text")
                        ?.optString("content")?.trim().orEmpty()
                    if (text.contains("view", ignoreCase = true)) {
                        viewCount = parseCompactViewCount(text)
                    } else if (text.isNotBlank() && published == null) {
                        published = text
                    }
                }
            }
        }

        val durationText = lockup.optJSONObject("contentImage")
            ?.optJSONObject("thumbnailViewModel")
            ?.optJSONArray("overlays")
            ?.let { overlays ->
                var badge: String? = null
                var i = 0
                while (i < overlays.length() && badge == null) {
                    val badges = overlays.optJSONObject(i)
                        ?.optJSONObject("thumbnailBottomOverlayViewModel")
                        ?.optJSONArray("badges")
                    if (badges != null) {
                        for (j in 0 until badges.length()) {
                            val text = badges.optJSONObject(j)
                                ?.optJSONObject("thumbnailBadgeViewModel")
                                ?.optString("text").orEmpty()
                            if (Regex("^\\d+(:\\d{2}){1,2}$").matches(text)) {
                                badge = text
                                break
                            }
                        }
                    }
                    i++
                }
                badge
            }

        val thumbnails = lockup.optJSONObject("contentImage")
            ?.optJSONObject("thumbnailViewModel")
            ?.optJSONObject("image")
            ?.optJSONArray("sources")
        val chosen = ArtworkUrlResolver.chooseLargest(parseThumbnails(thumbnails))
        val artworkUrl = ArtworkUrlResolver.bestUrl(videoId, chosen)

        return Track(
            id = videoId,
            title = title.replace(Regex("\\s+"), " ").trim().take(220),
            artist = channelName,
            durationSeconds = parseDurationToSeconds(durationText.orEmpty()),
            artworkUrl = artworkUrl,
            channel = channelName,
            channelId = channelId,
            publishedText = published,
            viewCount = viewCount
        )
    }

    private fun findChannelContinuation(root: JSONObject): String? {
        var token: String? = null
        fun walk(value: Any?) {
            if (token != null) return
            when (value) {
                is JSONObject -> {
                    val command = value.optJSONObject("continuationCommand")
                    if (command != null &&
                        command.optString("request") == "CONTINUATION_REQUEST_TYPE_BROWSE"
                    ) {
                        token = command.optString("token").takeIf { it.isNotBlank() }
                        if (token != null) return
                    }
                    for (key in value.keys()) walk(value.opt(key))
                }
                is JSONArray -> for (i in 0 until value.length()) walk(value.opt(i))
            }
        }
        walk(root)
        return token
    }

    private fun parseVideoRenderer(videoRenderer: JSONObject): Track? {
        val videoId = videoRenderer.optString("videoId")
        if (videoId.isBlank()) return null

        val titleObj = videoRenderer.optJSONObject("title")
        val title = titleObj?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
            ?: titleObj?.optString("simpleText") ?: return null

        val ownerObj = videoRenderer.optJSONObject("ownerText")
            ?: videoRenderer.optJSONObject("shortBylineText")
        val ownerRun = ownerObj?.optJSONArray("runs")?.optJSONObject(0)
        val artist = ownerRun?.optString("text") ?: "YouTube Music"
        val channelId = ownerRun?.optJSONObject("navigationEndpoint")
            ?.optJSONObject("browseEndpoint")
            ?.optString("browseId")
            ?.takeIf { it.startsWith("UC") }

        val lengthText = videoRenderer.optJSONObject("lengthText")?.optString("simpleText") ?: ""
        val durationSeconds = parseDurationToSeconds(lengthText)

        val thumbnailArray = videoRenderer.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
        val chosen = ArtworkUrlResolver.chooseLargest(parseThumbnails(thumbnailArray))
        val artworkUrl = ArtworkUrlResolver.bestUrl(videoId, chosen)

        val description = videoRenderer.optJSONArray("detailedMetadataSnippets")
            ?.optJSONObject(0)
            ?.optJSONObject("snippetText")
            ?.optJSONArray("runs")
            ?.let { runs ->
                buildString {
                    for (i in 0 until runs.length()) {
                        append(runs.optJSONObject(i)?.optString("text").orEmpty())
                    }
                }.trim().takeIf { it.isNotEmpty() }
            }

        val publishedText = videoRenderer.optJSONObject("publishedTimeText")
            ?.optString("simpleText")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        val viewCount = parseCompactViewCount(
            videoRenderer.optJSONObject("viewCountText")?.optString("simpleText").orEmpty()
        )

        return Track(
            id = videoId,
            title = title,
            artist = artist,
            durationSeconds = durationSeconds,
            artworkUrl = artworkUrl,
            channel = artist,
            channelId = channelId,
            description = description,
            categoryMetadata = "YouTube video",
            publishedText = publishedText,
            viewCount = viewCount
        )
    }

    /** Parses "1.2M views" / "12K views" / "1,234 views" without inventing a number. */
    internal fun parseCompactViewCount(raw: String): Long? {
        val text = raw.trim().lowercase()
        if (text.isBlank()) return null
        val match = Regex("([0-9][0-9,.]*)\\s*([kmb])?").find(text) ?: return null
        val base = match.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null
        val multiplier = when (match.groupValues[2]) {
            "k" -> 1_000.0
            "m" -> 1_000_000.0
            "b" -> 1_000_000_000.0
            else -> 1.0
        }
        return (base * multiplier).toLong().takeIf { it > 0 }
    }

    private fun parseThumbnails(array: JSONArray?): List<ArtworkThumbnail> {
        if (array == null || array.length() == 0) return emptyList()
        val thumbnails = mutableListOf<ArtworkThumbnail>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val url = item.optString("url")
            if (url.isBlank()) continue
            thumbnails.add(
                ArtworkThumbnail(
                    url = url,
                    width = item.optInt("width", 0),
                    height = item.optInt("height", 0)
                )
            )
        }
        return thumbnails
    }

    private fun parseDurationToSeconds(text: String): Long {
        if (text.isBlank() || !text.contains(":")) return 0L
        val parts = text.trim().split(":")
        return try {
            if (parts.size == 2) {
                parts[0].toLong() * 60 + parts[1].toLong()
            } else if (parts.size == 3) {
                parts[0].toLong() * 3600 + parts[1].toLong() * 60 + parts[2].toLong()
            } else {
                0L
            }
        } catch (e: Exception) {
            0L
        }
    }

    companion object {
        private const val TAG = "InnerTubeApiClient"

        /** Hard cap on playlist pages: 20 pages is roughly 2,000 videos. */
        private const val MAX_PLAYLIST_PAGES = 20

        /** Shared browser-like UA used for direct media (googlevideo) requests. */
        const val MEDIA_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
    }
}
