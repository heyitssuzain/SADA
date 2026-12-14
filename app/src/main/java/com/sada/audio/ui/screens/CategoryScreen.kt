package com.sada.audio.ui.screens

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
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sada.audio.SadaApplication
import com.sada.audio.content.ContentCategory
import com.sada.audio.content.VerificationStatus
import com.sada.audio.domain.model.Track
import com.sada.audio.ui.components.EmptyState
import com.sada.audio.ui.components.Hairline
import com.sada.audio.ui.components.SadaHeader
import com.sada.audio.ui.components.SadaIcons
import com.sada.audio.ui.components.TrackRow
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import kotlinx.coroutines.launch

@Composable
fun CategoryScreen(
    categoryKey: String,
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit,
    onCreator: (String) -> Unit,
    onOpenPolicy: () -> Unit,
    onMessage: (String) -> Unit
) {
    val app = SadaApplication.from(LocalContext.current)
    val scope = rememberCoroutineScope()
    val category = ContentCategory.fromKey(categoryKey)
    val records by app.registryRepository.records.collectAsStateWithLifecycle(emptyList())
    val favorites by app.musicRepository.getFavorites().collectAsStateWithLifecycle(emptyList())
    val playback by app.playerManager.playbackState.collectAsStateWithLifecycle()
    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }

    val tracks: List<Track> = remember(records, category) {
        if (category == null) emptyList()
        else records
            .filter { it.status == VerificationStatus.APPROVED && it.category == category }
            .sortedWith(compareBy({ it.creator.lowercase() }, { it.title.lowercase() }))
            .map(app.registryRepository::toTrack)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            SadaHeader(
                title = category?.label ?: "Unknown category",
                eyebrow = "Reviewed collection",
                subtitle = if (category == null) {
                    "This category is not part of SADA."
                } else {
                    "${tracks.size} approved recording${if (tracks.size == 1) "" else "s"}. Only these can be played."
                },
                onBack = onBack
            )
        }

        if (category != null) {
            item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column {
                        Text(
                            text = category.arabicLabel,
                            style = MaterialTheme.typography.headlineMedium.copy(textDirection = TextDirection.Content),
                            color = Olive
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = description(category),
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryDim
                        )
                        Spacer(Modifier.height(16.dp))
                        Hairline()
                    }
                }
            }
        }

        if (tracks.isEmpty()) {
            item {
                EmptyState(
                    title = if (category == null) "Nothing here" else "Awaiting review",
                    message = if (category == null) {
                        "Choose a category from Explore."
                    } else {
                        "No recording in this category has completed review yet. SADA does not fill the gap with keyword matches."
                    },
                    icon = SadaIcons.Library,
                    actionLabel = "How verification works",
                    onAction = onOpenPolicy
                )
            }
        }

        items(tracks, key = { it.id }) { track ->
            val record = remember(track.id, records) {
                records.firstOrNull { it.recordingId == track.id }
            }
            TrackRow(
                track = track,
                category = category,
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
                onMessage = onMessage
            )
            if (record?.titleArabic != null) {
                Text(
                    text = record.titleArabic,
                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                    color = Muted,
                    modifier = Modifier.padding(start = 80.dp, end = 20.dp, bottom = 6.dp)
                )
            }
        }

        item {
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    SadaIcons.Verified,
                    contentDescription = null,
                    tint = Olive,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = "Every entry was reviewed as this exact recording.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted
                )
            }
        }
    }
}

private fun description(category: ContentCategory): String = when (category) {
    ContentCategory.NAAT -> "Poetry in praise of the Prophet Muhammad ﷺ, presented as a recording rather than a genre label."
    ContentCategory.NASHEED -> "Vocal Islamic songs and chants. Instrumentation is not assumed; each recording is reviewed on its own."
    ContentCategory.MANQABAT -> "Poetry honouring the family and companions of the Prophet ﷺ."
    ContentCategory.HAMD -> "Praise and gratitude directed to Allah, including munajat."
    ContentCategory.QURAN -> "Recitation of the Qur'an. The reviewed recording is the reciter's own voice; no synthesis or substitution."
    ContentCategory.DUROOD -> "Durood and salawat, including the forms taught in the Sunnah."
    ContentCategory.LECTURE -> "Spoken reminders, khutbahs and lessons. A lecture is reviewed as a recording, not endorsed as a ruling."
    ContentCategory.DUA -> "Supplications and adhkar, including Qur'anic and prophetic duas."
}
