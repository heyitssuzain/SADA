package com.sada.audio.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sada.audio.SadaApplication
import com.sada.audio.content.PlaylistOrder
import com.sada.audio.ui.components.EmptyState
import com.sada.audio.ui.components.Hairline
import com.sada.audio.ui.components.SadaButton
import com.sada.audio.ui.components.SadaHeader
import com.sada.audio.ui.components.SadaIcons
import com.sada.audio.ui.components.TrackRow
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import kotlinx.coroutines.launch

@Composable
fun PlaylistScreen(
    playlistId: String,
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit,
    onExplore: () -> Unit,
    onCreator: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val app = SadaApplication.from(LocalContext.current)
    val playlists by app.musicRepository.getPlaylists().collectAsStateWithLifecycle(emptyList())
    val tracks by app.musicRepository.getTracksForPlaylist(playlistId)
        .collectAsStateWithLifecycle(emptyList())
    val favorites by app.musicRepository.getFavorites().collectAsStateWithLifecycle(emptyList())
    val playback by app.playerManager.playbackState.collectAsStateWithLifecycle()
    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }
    val scope = rememberCoroutineScope()

    val playlist = remember(playlists, playlistId) { playlists.firstOrNull { it.id == playlistId } }

    fun move(from: Int, to: Int) {
        val currentIds = tracks.map { it.id }
        val reordered = PlaylistOrder.move(currentIds, from, to)
        if (reordered == currentIds) return
        scope.launch {
            app.musicRepository.reorderPlaylist(playlistId, reordered)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            SadaHeader(
                title = playlist?.name ?: "Playlist",
                eyebrow = "Local playlist",
                subtitle = "${tracks.size} recording${if (tracks.size == 1) "" else "s"} · stored on this device",
                onBack = onBack
            )
        }

        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                if (tracks.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SadaButton(
                            label = "Play all",
                            icon = SadaIcons.Play,
                            onClick = {
                                app.playerManager.playTrack(tracks.first(), tracks)
                                onOpenPlayer()
                            }
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(
                            text = "Shuffle",
                            style = MaterialTheme.typography.labelLarge,
                            color = Olive,
                            modifier = Modifier
                                .clickable {
                                    val shuffled = tracks.shuffled()
                                    app.playerManager.playTrack(shuffled.first(), shuffled)
                                    onOpenPlayer()
                                }
                                .padding(vertical = 8.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
                Text(
                    text = "Every recording here still needs an approved identity. Removing one from the playlist does not delete it from the registry.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
                Spacer(Modifier.height(14.dp))
                Hairline()
            }
        }

        if (tracks.isEmpty()) {
            item {
                EmptyState(
                    title = "This playlist is empty",
                    message = "Add approved recordings from Home, Explore or Search. Playlists never grant playback on their own.",
                    icon = SadaIcons.Queue,
                    actionLabel = "Browse the collection",
                    onAction = onExplore
                )
            }
        }

        itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
            TrackRow(
                track = track,
                category = app.gateway.categoryOf(track.id),
                isFavorite = track.id in favoriteIds,
                isCurrent = playback.currentTrack?.id == track.id,
                isPlaying = playback.isPlaying,
                offlineGranted = app.gateway.offlineGranted(track.id),
                onPlay = {
                    app.playerManager.playTrack(track, tracks)
                    onOpenPlayer()
                },
                onToggleFavorite = {
                    scope.launch {
                        app.musicRepository.toggleFavorite(track)
                        onMessage(if (track.id in favoriteIds) "Removed from favourites" else "Added to favourites")
                    }
                },
                onPlayNext = {
                    app.playerManager.playNext(track)
                    onMessage("Playing next")
                },
                onAddToQueue = {
                    app.playerManager.addToQueue(track)
                    onMessage("Added to queue")
                },
                onOpenCreator = { onCreator(track.artist) },
                onMoveUp = if (index > 0) {
                    { move(index, index - 1) }
                } else {
                    null
                },
                onMoveDown = if (index < tracks.lastIndex) {
                    { move(index, index + 1) }
                } else {
                    null
                },
                onRemoveFromPlaylist = {
                    scope.launch {
                        app.musicRepository.removeTrackFromPlaylist(playlistId, track.id)
                        onMessage("Removed from playlist")
                    }
                },
                onMessage = onMessage
            )
        }

        item {
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Order is saved locally. Moving a recording changes only this playlist.",
                style = MaterialTheme.typography.bodySmall,
                color = IvoryDim,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }
}
