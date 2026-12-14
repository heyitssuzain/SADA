package com.sada.audio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sada.audio.content.ContentCategory
import com.sada.audio.playback.PlaybackState
import com.sada.audio.ui.theme.Hairline
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import com.sada.audio.ui.theme.Surface

@Composable
fun MiniPlayer(
    state: PlaybackState,
    category: ContentCategory?,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.currentTrack ?: return
    val progress = if (state.durationMs > 0L) {
        (state.currentPositionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Surface)
            .clickable(onClick = onOpen)
    ) {
        Hairline()
        Box {
            Box(
                Modifier
                    .fillMaxWidth(progress.coerceAtLeast(0.001f))
                    .height(1.dp)
                    .background(Olive.copy(alpha = 0.65f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrackArtwork(track = track, category = category, size = 40.dp)
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Ivory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = state.errorMessage ?: track.artist,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.errorMessage != null) MaterialTheme.colorScheme.error else IvoryDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (state.isLoading) {
                    Text(
                        text = "loading",
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
                IconButton(onClick = onToggle, modifier = Modifier.size(38.dp)) {
                    Icon(
                        if (state.isPlaying) SadaIcons.Pause else SadaIcons.Play,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                        tint = Ivory,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(38.dp)) {
                    Icon(
                        SadaIcons.Next,
                        contentDescription = "Next",
                        tint = IvoryDim,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
