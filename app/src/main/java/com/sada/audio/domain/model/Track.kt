package com.sada.audio.domain.model

import java.util.Locale

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val durationSeconds: Long = 0L,
    val artworkUrl: String = "",
    val streamUrl: String? = null,
    val isDownloaded: Boolean = false,
    val localFilePath: String? = null,
    val lyricsPlain: String? = null,
    val lyricsSynced: String? = null,
    val isFavorite: Boolean = false,
    /**
     * App-private original artwork, written by [com.sada.audio.data.artwork.ArtworkRepository]
     * for downloaded tracks. Null means "use the remote [artworkUrl]".
     */
    val artworkLocalPath: String? = null,
    val artworkWidth: Int = 0,
    val artworkHeight: Int = 0,
    val artworkSourceUrl: String? = null,
    val artworkUpdatedAt: Long = 0L,
    /**
     * Provider identity used by the content gateway. Provider + recording id are the exact
     * identity carried through stream resolution and re-resolution.
     */
    val provider: String = "YOUTUBE",
    /** Publishing channel, when discovery exposes it separately from the display artist. */
    val channel: String? = null,
    /** Stable provider channel identity (YouTube `UC…` id), used for follows and filtering. */
    val channelId: String? = null,
    /** Short provider description/snippet used only as advisory classification evidence. */
    val description: String? = null,
    /** BCP-47-ish language hint from the discovery lane, e.g. "ar", "ur", "hi", "en". */
    val language: String? = null,
    /** Provider tags/keywords when discovery or watch metadata exposes them. */
    val tags: List<String> = emptyList(),
    /** Provider category metadata (e.g. Music, Education), when available. */
    val categoryMetadata: String? = null,
    /** Classifier category key assigned during discovery; used for labels and grouping. */
    val categoryKey: String? = null,
    /** Human-readable provider publication text, e.g. "2 days ago". Never a fabricated date. */
    val publishedText: String? = null,
    /** Provider view count when available; used only as an internal ranking signal. */
    val viewCount: Long? = null
) {
    val formattedDuration: String
        get() {
            if (durationSeconds <= 0L) return "--:--"
            val minutes = durationSeconds / 60
            val seconds = durationSeconds % 60
            return String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
}

/**
 * A resolved, directly playable audio stream.
 *
 * @param url The direct media URL (googlevideo / local file).
 * @param mimeType Optional container mime type (e.g. "audio/webm", "audio/mp4", or
 * "application/x-mpegURL" for an HLS playlist), used to help the player parse
 * extension-less stream URLs reliably.
 * @param headers Per-stream HTTP headers that the CDN requires (YouTube needs a
 * Referer and the ANDROID/IOS User-Agent used to obtain the URL). Merged on top
 * of the player's default media headers.
 */
data class StreamInfo(
    val url: String,
    val mimeType: String? = null,
    val headers: Map<String, String> = emptyMap()
)

data class Playlist(
    val id: String,
    val name: String,
    val description: String = "",
    val coverArtworkUrl: String = "",
    val trackCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class LyricsLine(
    val timeMs: Long,
    val text: String,
    /**
     * Optional second-language line from a bilingual LRC (same timestamp as [text]).
     * Shown beneath the original when the translation toggle is on.
     */
    val translation: String? = null
)
