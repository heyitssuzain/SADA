package com.sada.audio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sada.audio.SadaApplication
import com.sada.audio.content.VerificationStatus
import com.sada.audio.data.local.entities.DownloadEntity
import com.sada.audio.domain.model.Playlist
import com.sada.audio.domain.model.Track
import com.sada.audio.ui.components.EmptyState
import com.sada.audio.ui.components.Hairline
import com.sada.audio.ui.components.SadaHeader
import com.sada.audio.ui.components.SadaIcons
import com.sada.audio.ui.components.ThinProgress
import com.sada.audio.ui.components.TrackArtwork
import com.sada.audio.ui.components.TrackRow
import com.sada.audio.ui.theme.Hairline as HairlineColor
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import kotlinx.coroutines.launch

private enum class LibraryTab(val label: String) {
    FAVOURITES("Favourites"),
    DOWNLOADS("Offline"),
    PLAYLISTS("Playlists"),
    HISTORY("History")
}

@Composable
fun LibraryScreen(
    onOpenPlayer: () -> Unit,
    onPlaylist: (String) -> Unit,
    onCreator: (String) -> Unit,
    onSettings: () -> Unit,
    onMessage: (String) -> Unit
) {
    val app = SadaApplication.from(LocalContext.current)
    val favorites by app.musicRepository.getFavorites().collectAsStateWithLifecycle(emptyList())
    val playlists by app.musicRepository.getPlaylists().collectAsStateWithLifecycle(emptyList())
    val downloads by app.downloadManager.downloadsFlow.collectAsStateWithLifecycle(emptyList())
    val downloadedTracks by app.musicRepository.getDownloadedTracks()
        .collectAsStateWithLifecycle(emptyList())
    val history by app.musicRepository.getRecentlyPlayed(40).collectAsStateWithLifecycle(emptyList())
    val records by app.registryRepository.records.collectAsStateWithLifecycle(emptyList())
    val playback by app.playerManager.playbackState.collectAsStateWithLifecycle()
    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }
    val approvedIds = remember(records) {
        records.filter { it.status == VerificationStatus.APPROVED }.map { it.recordingId }.toSet()
    }
    val downloadedById = remember(downloadedTracks) { downloadedTracks.associateBy { it.id } }
    val storageBytes = remember(downloads) {
        downloads.filter { it.status == "COMPLETED" }.sumOf { it.totalBytes }
    }

    var tab by remember { mutableStateOf(LibraryTab.FAVOURITES) }
    var createOpen by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Playlist?>(null) }
    var deleteTarget by remember { mutableStateOf<Playlist?>(null) }
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 30.dp)
    ) {
        item {
            SadaHeader(
                title = "Library",
                eyebrow = "On this device",
                subtitle = "${favorites.size} favourites · ${playlists.size} playlists · ${downloads.count { it.status == "COMPLETED" }} offline · ${formatBytes(storageBytes)}"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                LibraryTab.entries.forEach { entry ->
                    Column(
                        Modifier.clickable { tab = entry },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (tab == entry) Ivory else Muted
                        )
                        Spacer(Modifier.height(7.dp))
                        Box(
                            Modifier
                                .width(22.dp)
                                .height(2.dp)
                                .background(if (tab == entry) Olive else androidx.compose.ui.graphics.Color.Transparent)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Hairline()
            Spacer(Modifier.height(12.dp))
        }

        when (tab) {
            LibraryTab.FAVOURITES -> {
                if (favorites.isEmpty()) {
                    item {
                        EmptyState(
                            title = "No favourites yet",
                            message = "Tap the heart on any approved recording. Favourites stay on this device and survive restarts.",
                            icon = SadaIcons.Heart
                        )
                    }
                } else {
                    items(favorites, key = { "fav_${it.id}" }) { track ->
                        ApprovedTrackRow(
                            track = track,
                            app = app,
                            isFavorite = track.id in favoriteIds,
                            isCurrent = playback.currentTrack?.id == track.id,
                            onOpenPlayer = onOpenPlayer,
                            onCreator = onCreator,
                            onMessage = onMessage
                        )
                    }
                }
            }

            LibraryTab.DOWNLOADS -> {
                item {
                    Text(
                        text = "Eligibility: a recording can be saved only when its review grants an offline copy. Streaming remains available for every approved recording. This build grants no new offline copies because the provider's terms are not clear enough.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                    Text(
                        text = "Storage used by offline copies: ${formatBytes(storageBytes)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Olive,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                    Text(
                        text = "Download quality is set in Settings.",
                        style = MaterialTheme.typography.labelLarge,
                        color = Olive,
                        modifier = Modifier
                            .clickable(onClick = onSettings)
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                }
                if (downloads.isEmpty()) {
                    item {
                        EmptyState(
                            title = "No offline copies",
                            message = "A recording can only be saved when its review grants offline permission. Streams remain available for every approved recording.",
                            icon = SadaIcons.Download,
                            actionLabel = "Open settings",
                            onAction = onSettings
                        )
                    }
                } else {
                    items(downloads, key = { "dl_${it.trackId}" }) { download ->
                        DownloadRow(
                            download = download,
                            track = downloadedById[download.trackId],
                            approved = download.trackId in approvedIds,
                            onPlay = { track ->
                                app.playerManager.playTrack(track)
                                onOpenPlayer()
                            },
                            onPause = { app.downloadManager.pauseDownload(download.trackId) },
                            onResume = { app.downloadManager.resumeDownload(download.trackId) },
                            onCancel = { app.downloadManager.cancelDownload(download.trackId) },
                            onRetry = { app.downloadManager.retryDownload(download.trackId) },
                            onDismiss = {
                                scope.launch { app.downloadManager.dismissFailedDownload(download.trackId) }
                            },
                            onDelete = {
                                scope.launch {
                                    app.downloadManager.deleteDownload(download.trackId)
                                    onMessage("Offline copy removed")
                                }
                            }
                        )
                    }
                }
            }

            LibraryTab.PLAYLISTS -> {
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { createOpen = true }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(SadaIcons.Plus, contentDescription = null, tint = Olive, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("New playlist", style = MaterialTheme.typography.labelLarge, color = Olive)
                    }
                }
                if (playlists.isEmpty()) {
                    item {
                        EmptyState(
                            title = "No playlists yet",
                            message = "Build a sequence for a commute, a lesson, or a quiet evening. Playlists are stored locally.",
                            icon = SadaIcons.Library,
                            actionLabel = "Create a playlist",
                            onAction = { createOpen = true }
                        )
                    }
                } else {
                    items(playlists, key = { "pl_${it.id}" }) { playlist ->
                        PlaylistRow(
                            playlist = playlist,
                            onClick = { onPlaylist(playlist.id) },
                            onRename = { renameTarget = playlist },
                            onDelete = { deleteTarget = playlist }
                        )
                    }
                }
            }

            LibraryTab.HISTORY -> {
                if (history.isEmpty()) {
                    item {
                        EmptyState(
                            title = "Nothing played yet",
                            message = "Approved recordings you listen to will appear here, newest first.",
                            icon = SadaIcons.Clock
                        )
                    }
                } else {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = "Clear history",
                                style = MaterialTheme.typography.labelLarge,
                                color = Olive,
                                modifier = Modifier
                                    .clickable {
                                        scope.launch {
                                            app.musicRepository.clearHistory()
                                            onMessage("History cleared")
                                        }
                                    }
                                    .padding(vertical = 6.dp)
                            )
                        }
                    }
                    items(history, key = { "hist_${it.id}" }) { track ->
                        ApprovedTrackRow(
                            track = track,
                            app = app,
                            isFavorite = track.id in favoriteIds,
                            isCurrent = playback.currentTrack?.id == track.id,
                            onOpenPlayer = onOpenPlayer,
                            onCreator = onCreator,
                            onMessage = onMessage
                        )
                    }
                }
            }
        }
    }

    if (createOpen) {
        PlaylistNameDialog(
            title = "New playlist",
            initial = "",
            confirmLabel = "Create",
            onDismiss = { createOpen = false },
            onConfirm = { name ->
                scope.launch {
                    val id = app.musicRepository.createPlaylist(name)
                    createOpen = false
                    onPlaylist(id)
                }
            }
        )
    }

    if (renameTarget != null) {
        val target = renameTarget!!
        PlaylistNameDialog(
            title = "Rename playlist",
            initial = target.name,
            confirmLabel = "Save",
            onDismiss = { renameTarget = null },
            onConfirm = { name ->
                scope.launch {
                    app.musicRepository.renamePlaylist(target.id, name)
                    renameTarget = null
                }
            }
        )
    }

    if (deleteTarget != null) {
        val target = deleteTarget!!
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = com.sada.audio.ui.theme.SurfaceHigh,
            title = { Text("Delete playlist?", style = MaterialTheme.typography.headlineMedium, color = Ivory) },
            text = {
                Text(
                    "“${target.name}” will be removed. Favourites and offline copies are not affected.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryDim
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        app.musicRepository.deletePlaylist(target.id)
                        deleteTarget = null
                    }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Keep", color = IvoryDim) }
            }
        )
    }
}

@Composable
private fun ApprovedTrackRow(
    track: Track,
    app: SadaApplication,
    isFavorite: Boolean,
    isCurrent: Boolean,
    onOpenPlayer: () -> Unit,
    onCreator: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val approved = app.gateway.isPlayable(track)
    if (!approved) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(SadaIcons.Lock, contentDescription = null, tint = Muted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.titleMedium, color = Muted)
                Text("Not currently playable", style = MaterialTheme.typography.labelMedium, color = Muted)
            }
        }
        return
    }
    TrackRow(
        track = track,
        category = app.gateway.categoryOf(track),
        isFavorite = isFavorite,
        isCurrent = isCurrent,
        isPlaying = app.playerManager.playbackState.value.isPlaying,
        offlineGranted = app.gateway.offlineGranted(track.id),
        onPlay = {
            app.playerManager.playTrack(track)
            onOpenPlayer()
        },
        onToggleFavorite = {
            scope.launch {
                app.musicRepository.toggleFavorite(track)
                onMessage(if (isFavorite) "Removed from favourites" else "Added to favourites")
            }
        },
        onPlayNext = { app.playerManager.playNext(track); onMessage("Playing next") },
        onAddToQueue = { app.playerManager.addToQueue(track); onMessage("Added to queue") },
        onOpenCreator = { onCreator(track.artist) },
        onMessage = onMessage
    )
}

@Composable
private fun PlaylistRow(
    playlist: Playlist,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(52.dp)
                .background(com.sada.audio.ui.theme.SurfaceHigh, RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = playlist.name.take(1).uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = Olive
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                playlist.name,
                style = MaterialTheme.typography.titleMedium,
                color = Ivory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${playlist.trackCount} recording${if (playlist.trackCount == 1) "" else "s"}",
                style = MaterialTheme.typography.labelMedium,
                color = Muted
            )
        }
        Box {
            IconButton(onClick = { menu = true }, modifier = Modifier.size(34.dp)) {
                Icon(SadaIcons.More, contentDescription = "Playlist actions", tint = Muted, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(
                expanded = menu,
                onDismissRequest = { menu = false },
                containerColor = com.sada.audio.ui.theme.SurfaceHigh
            ) {
                DropdownMenuItem(
                    text = { Text("Rename", style = MaterialTheme.typography.bodyMedium) },
                    onClick = { menu = false; onRename() }
                )
                DropdownMenuItem(
                    text = { Text("Delete", style = MaterialTheme.typography.bodyMedium) },
                    onClick = { menu = false; onDelete() }
                )
            }
        }
    }
}

@Composable
private fun DownloadRow(
    download: DownloadEntity,
    track: Track?,
    approved: Boolean,
    onPlay: (Track) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TrackArtwork(
                track = track ?: Track(id = download.trackId, title = "", artist = ""),
                category = null,
                size = 40.dp
            )
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = track?.title ?: download.trackId,
                    style = MaterialTheme.typography.titleMedium,
                    color = Ivory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when (download.status) {
                        "COMPLETED" -> (if (approved) "Ready offline" else "Suspended — not playable") +
                            if (download.totalBytes > 0) " · ${formatBytes(download.totalBytes)}" else ""
                        "PAUSED" -> "Paused at ${download.progressPercent}%"
                        "FAILED" -> download.errorMessage ?: "Download failed"
                        else -> "${download.status.lowercase()} · ${download.progressPercent}%"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (download.status == "FAILED") MaterialTheme.colorScheme.error else Muted
                )
            }
            Icon(
                when (download.status) {
                    "COMPLETED" -> SadaIcons.DownloadDone
                    "FAILED" -> SadaIcons.Info
                    else -> SadaIcons.Download
                },
                contentDescription = null,
                tint = when (download.status) {
                    "COMPLETED" -> Olive
                    "FAILED" -> MaterialTheme.colorScheme.error
                    else -> Muted
                },
                modifier = Modifier.size(18.dp)
            )
        }
        if (download.status in setOf("DOWNLOADING", "RESOLVING", "QUEUED", "PAUSED")) {
            Spacer(Modifier.height(8.dp))
            ThinProgress(determinate = download.progressPercent / 100f)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            when (download.status) {
                "COMPLETED" -> {
                    if (approved && track != null) {
                        ActionText("Play") { onPlay(track) }
                    }
                    ActionText("Delete") { onDelete() }
                }
                "DOWNLOADING", "RESOLVING", "QUEUED" -> {
                    ActionText("Pause") { onPause() }
                    ActionText("Cancel") { onCancel() }
                }
                "PAUSED" -> {
                    ActionText("Resume") { onResume() }
                    ActionText("Delete") { onDelete() }
                }
                "FAILED", "CANCELLED" -> {
                    ActionText("Retry") { onRetry() }
                    ActionText("Dismiss") { onDismiss() }
                }
            }
        }
    }
    Hairline(Modifier.padding(horizontal = 20.dp), color = HairlineColor)
}

@Composable
private fun ActionText(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = Olive,
        modifier = Modifier.clickable(onClick = onClick).padding(vertical = 2.dp)
    )
}

@Composable
private fun PlaylistNameDialog(
    title: String,
    initial: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = com.sada.audio.ui.theme.SurfaceHigh,
        title = { Text(title, style = MaterialTheme.typography.headlineMedium, color = Ivory) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(80) },
                singleLine = true,
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.trim().isNotEmpty()) onConfirm(name.trim()) },
                enabled = name.trim().isNotEmpty()
            ) { Text(confirmLabel, color = Olive) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = IvoryDim) }
        }
    )
}

private fun formatBytes(bytes: Long): String = when {
    bytes <= 0L -> "0 MB"
    bytes >= 1_073_741_824L -> String.format(java.util.Locale.US, "%.1f GB", bytes / 1_073_741_824.0)
    bytes >= 1_048_576L -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1_048_576.0)
    else -> String.format(java.util.Locale.US, "%.0f KB", bytes / 1_024.0)
}
