package com.sada.audio.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Icon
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
import com.sada.audio.content.VerificationStatus
import com.sada.audio.domain.model.Track
import com.sada.audio.ui.components.EmptyState
import com.sada.audio.ui.components.Hairline
import com.sada.audio.ui.components.SadaButton
import com.sada.audio.ui.components.SadaHeader
import com.sada.audio.ui.components.SadaIcons
import com.sada.audio.ui.components.TrackRow
import com.sada.audio.ui.theme.Champagne
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import kotlinx.coroutines.launch

@Composable
fun CreatorScreen(
    creatorName: String,
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenPolicy: () -> Unit,
    onMessage: (String) -> Unit
) {
    val app = SadaApplication.from(LocalContext.current)
    val scope = rememberCoroutineScope()
    val records by app.registryRepository.records.collectAsStateWithLifecycle(emptyList())
    val favorites by app.musicRepository.getFavorites().collectAsStateWithLifecycle(emptyList())
    val playback by app.playerManager.playbackState.collectAsStateWithLifecycle()
    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }

    val approved = remember(records, creatorName) {
        records.filter {
            it.status == VerificationStatus.APPROVED &&
                it.creator.equals(creatorName, ignoreCase = true)
        }
    }
    val tracks: List<Track> = remember(approved) {
        approved
            .sortedWith(compareBy({ it.category.ordinal }, { it.title.lowercase() }))
            .map(app.registryRepository::toTrack)
    }
    val categories = remember(approved) { approved.map { it.category }.distinct() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            SadaHeader(
                title = creatorName.ifBlank { "Unknown creator" },
                eyebrow = "Reviewed voice",
                subtitle = "${tracks.size} approved recording${if (tracks.size == 1) "" else "s"}",
                onBack = onBack
            )
        }

        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        SadaIcons.Verified,
                        contentDescription = null,
                        tint = Olive,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "Identity is tied to the recording, not to a keyword.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted
                    )
                }
                Spacer(Modifier.height(12.dp))
                if (categories.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        categories.forEach { category ->
                            Text(
                                text = category.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Champagne,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
                if (tracks.isNotEmpty()) {
                    SadaButton(
                        label = "Play all",
                        icon = SadaIcons.Play,
                        onClick = {
                            app.playerManager.playTrack(tracks.first(), tracks)
                            onOpenPlayer()
                        }
                    )
                    Spacer(Modifier.height(16.dp))
                }
                Hairline()
            }
        }

        if (tracks.isEmpty()) {
            item {
                EmptyState(
                    title = "No approved recordings",
                    message = "This voice has no approved recording on this device. SADA does not infer approval from a name.",
                    icon = SadaIcons.Lock,
                    actionLabel = "How verification works",
                    onAction = onOpenPolicy
                )
            }
        }

        items(tracks, key = { it.id }) { track ->
            val record = remember(track.id, approved) {
                approved.firstOrNull { it.recordingId == track.id }
            }
            TrackRow(
                track = track,
                category = record?.category,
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
                onOpenCreator = null,
                onMessage = onMessage
            )
        }

        item {
            Spacer(Modifier.height(22.dp))
            Text(
                text = "A creator page lists only recordings that passed review. It is not an endorsement of every statement in a lecture.",
                style = MaterialTheme.typography.bodySmall,
                color = IvoryDim,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }
}
