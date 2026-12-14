package com.sada.audio.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.sada.audio.content.ContentCategory
import com.sada.audio.content.ContentClassifier
import com.sada.audio.data.local.entities.DownloadEntity
import com.sada.audio.domain.model.Track
import com.sada.audio.ui.theme.Hairline
import com.sada.audio.ui.theme.Ink
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import kotlinx.coroutines.launch

@Composable
fun TrackRow(
    track: Track,
    category: ContentCategory?,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    download: DownloadEntity? = null,
    offlineGranted: Boolean = true,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onOpenCreator: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onMessage: (String) -> Unit = {}
) {
    var menuOpen by remember { mutableStateOf(false) }
    var playlistDialogOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(horizontal = 20.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            TrackArtwork(track = track, category = category, size = 48.dp)
            if (isCurrent) {
                Icon(
                    SadaIcons.Wave,
                    contentDescription = null,
                    tint = if (isPlaying) Olive else Muted,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .size(12.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) Olive else Ivory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = IvoryDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (category != null || download != null) {
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (category != null) {
                        CategoryLabel(category.label)
                    }
                    if (download != null) {
                        if (category != null) {
                            Text(" · ", style = MaterialTheme.typography.labelSmall, color = Muted)
                        }
                        when (download.status) {
                            "DOWNLOADING", "RESOLVING", "QUEUED" ->
                                Text(
                                    text = "${download.status.lowercase()} ${download.progressPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Olive
                                )
                            "COMPLETED" ->
                                Text("offline", style = MaterialTheme.typography.labelSmall, color = Olive)
                            "FAILED" ->
                                Text("failed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            else -> Unit
                        }
                    }
                }
            }
        }
        if (track.durationSeconds > 0 && download == null) {
            Text(
                text = track.formattedDuration,
                style = MaterialTheme.typography.labelMedium,
                color = Muted
            )
        }
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(34.dp)) {
                Icon(
                    SadaIcons.More,
                    contentDescription = "More actions",
                    tint = Muted,
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                containerColor = com.sada.audio.ui.theme.SurfaceHigh
            ) {
                DropdownMenuItem(
                    text = { Text("Play next", style = MaterialTheme.typography.bodyMedium) },
                    onClick = { menuOpen = false; onPlayNext() }
                )
                DropdownMenuItem(
                    text = { Text("Add to queue", style = MaterialTheme.typography.bodyMedium) },
                    onClick = { menuOpen = false; onAddToQueue() }
                )
                DropdownMenuItem(
                    text = { Text("Add to playlist", style = MaterialTheme.typography.bodyMedium) },
                    onClick = { menuOpen = false; playlistDialogOpen = true }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            if (isFavorite) "Remove from favourites" else "Add to favourites",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    onClick = { menuOpen = false; onToggleFavorite() }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            if (offlineGranted) "Download" else "Offline copy not permitted",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    onClick = {
                        menuOpen = false
                        if (offlineGranted) {
                            SadaApplication.from(context).downloadManager.downloadTrack(track)
                            onMessage("Download started")
                        } else {
                            onMessage("Dynamic discoveries are streaming-only; offline saving needs an explicit registry grant.")
                        }
                    }
                )
                if (onMoveUp != null || onMoveDown != null) {
                    if (onMoveUp != null) {
                        DropdownMenuItem(
                            text = { Text("Move up", style = MaterialTheme.typography.bodyMedium) },
                            onClick = { menuOpen = false; onMoveUp() }
                        )
                    }
                    if (onMoveDown != null) {
                        DropdownMenuItem(
                            text = { Text("Move down", style = MaterialTheme.typography.bodyMedium) },
                            onClick = { menuOpen = false; onMoveDown() }
                        )
                    }
                }
                if (onRemoveFromPlaylist != null) {
                    DropdownMenuItem(
                        text = { Text("Remove from playlist", style = MaterialTheme.typography.bodyMedium) },
                        onClick = { menuOpen = false; onRemoveFromPlaylist() }
                    )
                }
                if (onOpenCreator != null) {
                    DropdownMenuItem(
                        text = { Text("More by ${track.artist}", style = MaterialTheme.typography.bodyMedium, maxLines = 1) },
                        onClick = { menuOpen = false; onOpenCreator() }
                    )
                }
            }
        }
    }

    if (playlistDialogOpen) {
        AddToPlaylistDialog(track = track, onDismiss = { playlistDialogOpen = false })
    }
}

@Composable
fun CandidateRow(
    track: Track,
    classification: ContentClassifier.Result,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            TrackArtwork(track = track, category = classification.category, size = 48.dp)
            Icon(
                SadaIcons.Lock,
                contentDescription = null,
                tint = IvoryDim,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .size(14.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = IvoryDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "REVIEW · ${classification.category.label} · not playable",
                style = MaterialTheme.typography.labelSmall,
                color = Muted
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Review",
            style = MaterialTheme.typography.labelSmall,
            color = Olive
        )
    }
}

@Composable
fun AddToPlaylistDialog(track: Track, onDismiss: () -> Unit) {
    val app = SadaApplication.from(LocalContext.current)
    val playlists by app.musicRepository.getPlaylists().collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    var newName by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = com.sada.audio.ui.theme.SurfaceHigh,
        title = {
            Text("Add to playlist", style = MaterialTheme.typography.headlineMedium, color = Ivory)
        },
        text = {
            Column(Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState())) {
                if (playlists.isEmpty()) {
                    Text(
                        "No playlists yet. Create one below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryDim
                    )
                }
                playlists.forEach { playlist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                scope.launch {
                                    app.musicRepository.addTrackToPlaylist(playlist.id, track)
                                    onDismiss()
                                }
                            }
                            .padding(vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = Ivory,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${playlist.trackCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Muted
                        )
                    }
                    Hairline()
                }
                Spacer(Modifier.height(14.dp))
                if (creating) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Playlist name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { creating = false }) {
                            Text("Cancel", color = IvoryDim)
                        }
                        TextButton(
                            onClick = {
                                val name = newName.trim()
                                if (name.isNotEmpty()) {
                                    scope.launch {
                                        val id = app.musicRepository.createPlaylist(name)
                                        app.musicRepository.addTrackToPlaylist(id, track)
                                        onDismiss()
                                    }
                                }
                            }
                        ) {
                            Text("Create", color = Olive)
                        }
                    }
                } else {
                    Text(
                        text = "+  New playlist",
                        style = MaterialTheme.typography.labelLarge,
                        color = Olive,
                        modifier = Modifier
                            .clickable { creating = true }
                            .padding(vertical = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = Olive) }
        }
    )
}
