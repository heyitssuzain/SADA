package com.sada.audio.data.local

import com.sada.audio.data.local.entities.TrackEntity

/**
 * Metadata upserts must never erase offline state.
 *
 * Search results, history writes and favourite toggles all carry a [TrackEntity] whose
 * `isDownloaded`/`localFilePath` fields describe only that screen's copy. Inserting it with
 * SQLite REPLACE used to flip a downloaded song back to "not downloaded" a day later (or as
 * soon as it was searched/played again), even though the audio file was still on disk.
 */
internal object TrackMetadataMerge {

    fun merge(existing: TrackEntity?, incoming: TrackEntity): TrackEntity {
        if (existing == null) return incoming
        return incoming.copy(
            // Download state is owned by DownloadManager, never by metadata refreshes.
            isDownloaded = existing.isDownloaded,
            localFilePath = existing.localFilePath,
            // A null lyrics value from a search result must not erase cached lyrics.
            lyricsPlain = incoming.lyricsPlain ?: existing.lyricsPlain,
            lyricsSynced = incoming.lyricsSynced ?: existing.lyricsSynced,
            // Artwork is owned by ArtworkRepository. A search result carries no local path,
            // so preserve the persisted file/dimensions instead of clearing them.
            artworkLocalPath = incoming.artworkLocalPath
                ?.takeIf { it.isNotBlank() }
                ?: existing.artworkLocalPath,
            artworkWidth = if (incoming.artworkWidth > 0) incoming.artworkWidth else existing.artworkWidth,
            artworkHeight = if (incoming.artworkHeight > 0) incoming.artworkHeight else existing.artworkHeight,
            artworkSourceUrl = incoming.artworkSourceUrl
                ?.takeIf { it.isNotBlank() }
                ?: existing.artworkSourceUrl,
            artworkUpdatedAt = maxOf(incoming.artworkUpdatedAt, existing.artworkUpdatedAt),
            lastAccessedAt = existing.lastAccessedAt,
            // Discovery metadata only replaces an existing value when the new result
            // actually carried metadata. This keeps dynamic ALLOW authorisation stable
            // through history/favourite writes that use a leaner Track copy.
            channel = incoming.channel?.takeIf { it.isNotBlank() } ?: existing.channel,
            channelId = incoming.channelId?.takeIf { it.isNotBlank() } ?: existing.channelId,
            description = incoming.description?.takeIf { it.isNotBlank() } ?: existing.description,
            language = incoming.language?.takeIf { it.isNotBlank() } ?: existing.language,
            tags = incoming.tags.ifBlank { existing.tags },
            categoryMetadata = incoming.categoryMetadata?.takeIf { it.isNotBlank() }
                ?: existing.categoryMetadata,
            categoryKey = incoming.categoryKey?.takeIf { it.isNotBlank() } ?: existing.categoryKey,
            publishedText = incoming.publishedText?.takeIf { it.isNotBlank() } ?: existing.publishedText,
            viewCount = incoming.viewCount ?: existing.viewCount
        )
    }
}
