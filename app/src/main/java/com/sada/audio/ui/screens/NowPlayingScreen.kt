package com.sada.audio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sada.audio.SadaApplication
import com.sada.audio.content.ContentClassifier
import com.sada.audio.content.VerificationStatus
import com.sada.audio.domain.model.Track
import com.sada.audio.playback.RepeatMode
import com.sada.audio.ui.components.AddToPlaylistDialog
import com.sada.audio.ui.components.EmptyState
import com.sada.audio.ui.components.Hairline
import com.sada.audio.ui.components.HeroArtwork
import com.sada.audio.ui.components.InlineNotice
import com.sada.audio.ui.components.SadaIcons
import com.sada.audio.ui.components.ThinProgress
import com.sada.audio.ui.components.TrackArtwork
import com.sada.audio.ui.components.VerifiedMark
import com.sada.audio.ui.theme.Champagne
import com.sada.audio.ui.theme.Hairline as HairlineColor
import com.sada.audio.ui.theme.Ink
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import com.sada.audio.ui.theme.Sunflower
import com.sada.audio.ui.theme.SurfaceHigh
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun NowPlayingScreen(
    onBack: () -> Unit,
    onCreator: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val app = SadaApplication.from(LocalContext.current)
    val scope = rememberCoroutineScope()
    val playback by app.playerManager.playbackState.collectAsStateWithLifecycle()
    val favorites by app.musicRepository.getFavorites().collectAsStateWithLifecycle(emptyList())
    val sleepMinutes by app.playerManager.sleepTimerMinutes.collectAsStateWithLifecycle()
    val sleepRemaining by app.playerManager.sleepTimerRemainingMs.collectAsStateWithLifecycle()
    val scopeRecords by app.registryRepository.records.collectAsStateWithLifecycle(emptyList())

    val track = playback.currentTrack
    val favorite = remember(track?.id, favorites) { favorites.any { it.id == track?.id } }
    val record = remember(track?.id, scopeRecords) {
        scopeRecords.firstOrNull { it.recordingId == track?.id }
    }
    val category = record?.category ?: track?.let { app.gateway.categoryOf(it) }
    val decision = track?.let { ContentClassifier.assess(it).decision }
    val offlineGranted = track?.let { app.gateway.offlineGranted(it.id) } == true

    var scrubFraction by remember(track?.id) { mutableStateOf<Float?>(null) }
    var speedDialog by remember { mutableStateOf(false) }
    var sleepDialog by remember { mutableStateOf(false) }
    var queueDialog by remember { mutableStateOf(false) }
    var playlistDialog by remember { mutableStateOf(false) }

    if (track == null) {
        Box(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column {
                EmptyState(
                    title = "Nothing playing",
                    message = "Choose a recording from Home, Explore or Search.",
                    icon = SadaIcons.Wave
                )
                TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Go back", color = Olive)
                }
            }
        }
        return
    }

    val duration = playback.durationMs.coerceAtLeast(0L)
    val position = playback.currentPositionMs.coerceAtLeast(0L)
    val fraction = if (duration > 0L) {
        (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val sliderValue = scrubFraction ?: fraction
    val sliderPositionMs = (sliderValue * duration).toLong().coerceIn(0L, duration.coerceAtLeast(0L))
    val isPlaying = playback.isPlaying

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Champagne.copy(alpha = 0.055f),
                    0.32f to Ink,
                    1f to Ink
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                    Icon(
                        SadaIcons.ChevronDown,
                        contentDescription = "Close player",
                        tint = Ivory,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = when {
                        record?.status == VerificationStatus.APPROVED -> "VERIFIED RECORDING"
                        decision == ContentClassifier.Decision.ALLOW -> "METADATA ALLOW"
                        else -> "PLAYING"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (record?.status == VerificationStatus.APPROVED) Olive else Muted
                )
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = { queueDialog = true },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        SadaIcons.Queue,
                        contentDescription = "Queue",
                        tint = IvoryDim,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

        HeroArtwork(
            track = track,
            category = category,
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .widthIn(max = 380.dp)
                .aspectRatio(1f),
            corner = 28.dp
        )

        Spacer(Modifier.height(22.dp))

        Row(
            modifier = Modifier.height(26.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            playback.visualizerAmplitudes.take(18).forEach { amplitude ->
                Box(
                    Modifier
                        .width(2.5.dp)
                        .height((4 + (amplitude.coerceIn(0f, 1f) * 22)).dp)
                        .background(
                            if (isPlaying) Olive.copy(alpha = 0.55f + amplitude * 0.4f)
                            else HairlineColor,
                            CircleShape
                        )
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Text(
            text = track.title,
            style = MaterialTheme.typography.headlineLarge,
            color = Ivory,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = track.artist,
            style = MaterialTheme.typography.bodyLarge,
            color = IvoryDim,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clickable { onCreator(track.artist) }
                .padding(vertical = 2.dp)
        )
        record?.titleArabic?.let { arabic ->
            Spacer(Modifier.height(5.dp))
            Text(
                text = arabic,
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                color = Muted,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (record?.status == VerificationStatus.APPROVED) {
                VerifiedMark(compact = true)
            } else {
                Text(
                    text = "METADATA-CHECKED DISCOVERY",
                    style = MaterialTheme.typography.labelSmall,
                    color = Olive
                )
            }
            if (category != null) {
                Spacer(Modifier.width(9.dp))
                Text("·", style = MaterialTheme.typography.labelSmall, color = Muted)
                Spacer(Modifier.width(9.dp))
                Text(
                    text = category.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Champagne
                )
            }
        }

        if (playback.isLoading) {
            Spacer(Modifier.height(16.dp))
            ThinProgress()
            Spacer(Modifier.height(7.dp))
            Text(
                text = "Resolving the reviewed recording…",
                style = MaterialTheme.typography.labelSmall,
                color = Muted
            )
        }

        if (playback.errorMessage != null) {
            Spacer(Modifier.height(16.dp))
            InlineNotice(
                text = playback.errorMessage ?: "",
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(onClick = { app.playerManager.retryCurrent() }) {
                    Text("Retry", color = Olive)
                }
                TextButton(onClick = { app.playerManager.clearError() }) {
                    Text("Dismiss", color = IvoryDim)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Slider(
            value = sliderValue,
            onValueChange = { scrubFraction = it },
            onValueChangeFinished = {
                app.playerManager.seekTo(sliderPositionMs)
                scrubFraction = null
            },
            enabled = duration > 0L,
            colors = SliderDefaults.colors(
                thumbColor = Olive,
                activeTrackColor = Olive,
                inactiveTrackColor = HairlineColor
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatTime(if (scrubFraction != null) sliderPositionMs else position),
                style = MaterialTheme.typography.labelMedium,
                color = Muted
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (duration > 0L) formatTime(duration) else "--:--",
                style = MaterialTheme.typography.labelMedium,
                color = Muted
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IconButton(onClick = { app.playerManager.toggleShuffle() }) {
                Icon(
                    SadaIcons.Shuffle,
                    contentDescription = if (playback.isShuffle) "Shuffle on" else "Shuffle off",
                    tint = if (playback.isShuffle) Olive else IvoryDim,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = { app.playerManager.playPrevious() }) {
                Icon(
                    SadaIcons.Previous,
                    contentDescription = "Previous",
                    tint = Ivory,
                    modifier = Modifier.size(26.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(Sunflower)
                    .clickable { app.playerManager.togglePlayPause() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isPlaying) SadaIcons.Pause else SadaIcons.Play,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Ivory,
                    modifier = Modifier.size(30.dp)
                )
            }
            IconButton(onClick = { app.playerManager.playNext() }) {
                Icon(
                    SadaIcons.Next,
                    contentDescription = "Next",
                    tint = Ivory,
                    modifier = Modifier.size(26.dp)
                )
            }
            IconButton(onClick = { app.playerManager.toggleRepeat() }) {
                Icon(
                    if (playback.repeatMode == RepeatMode.ONE) SadaIcons.RepeatOne else SadaIcons.Repeat,
                    contentDescription = when (playback.repeatMode) {
                        RepeatMode.OFF -> "Repeat off"
                        RepeatMode.ALL -> "Repeat all"
                        RepeatMode.ONE -> "Repeat one"
                    },
                    tint = if (playback.repeatMode == RepeatMode.OFF) IvoryDim else Olive,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            PlayerAction(
                icon = if (favorite) SadaIcons.HeartFilled else SadaIcons.Heart,
                label = if (favorite) "Saved" else "Save",
                active = favorite,
                onClick = {
                    scope.launch {
                        app.musicRepository.toggleFavorite(track)
                        onMessage(if (favorite) "Removed from favourites" else "Added to favourites")
                    }
                }
            )
            PlayerAction(
                icon = SadaIcons.Speed,
                label = "${trimSpeed(playback.playbackSpeed)}×",
                active = playback.playbackSpeed != 1f,
                onClick = { speedDialog = true }
            )
            PlayerAction(
                icon = SadaIcons.Sleep,
                label = if (sleepMinutes > 0) "${(sleepRemaining / 60_000L).coerceAtLeast(0)}m" else "Sleep",
                active = sleepMinutes > 0,
                onClick = { sleepDialog = true }
            )
            PlayerAction(
                icon = SadaIcons.Queue,
                label = "Queue",
                active = false,
                onClick = { queueDialog = true }
            )
            PlayerAction(
                icon = SadaIcons.Plus,
                label = "Playlist",
                active = false,
                onClick = { playlistDialog = true }
            )
        }

        Spacer(Modifier.height(14.dp))
        Hairline()
        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (offlineGranted) "Offline copy permitted" else "Streaming only",
                    style = MaterialTheme.typography.titleMedium,
                    color = Ivory
                )
                Text(
                    text = if (offlineGranted) {
                        "This review grants a local copy for personal listening."
                    } else {
                        "Discovery playback is streaming-only; no offline copy is granted."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
            }
            Spacer(Modifier.width(10.dp))
            Icon(
                if (offlineGranted) SadaIcons.DownloadDone else SadaIcons.Lock,
                contentDescription = null,
                tint = if (offlineGranted) Olive else Muted,
                modifier = Modifier.size(18.dp)
            )
            if (offlineGranted) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Save",
                    style = MaterialTheme.typography.labelLarge,
                    color = Olive,
                    modifier = Modifier
                        .clickable {
                            app.downloadManager.downloadTrack(track)
                            onMessage("Download started")
                        }
                        .padding(6.dp)
                )
            } else {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Details",
                    style = MaterialTheme.typography.labelLarge,
                    color = IvoryDim,
                    modifier = Modifier
                        .clickable {
                            onMessage("Dynamic discoveries are streaming-only; offline saving needs an explicit grant.")
                        }
                        .padding(6.dp)
                )
            }
        }

        if (record != null && record.reviewNote.isNotBlank()) {
            Spacer(Modifier.height(18.dp))
            Column(Modifier.fillMaxWidth()) {
                Text(
                    text = "Review note",
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = record.reviewNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryDim
                )
                if (record.reviewedAtEpochMs > 0L) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "Reviewed " + formatDate(record.reviewedAtEpochMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted
                    )
                }
            }
        }

        Spacer(Modifier.height(26.dp).navigationBarsPadding())
        }
    }

    if (speedDialog) {
        ChoiceListDialog(
            title = "Playback speed",
            options = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f).map { it to "${trimSpeed(it)}×" },
            selected = playback.playbackSpeed,
            onDismiss = { speedDialog = false },
            onSelect = {
                app.playerManager.setSpeed(it)
                speedDialog = false
            }
        )
    }

    if (sleepDialog) {
        ChoiceListDialog(
            title = "Sleep timer",
            options = listOf(0 to "Off", 15 to "15 minutes", 30 to "30 minutes", 45 to "45 minutes", 60 to "60 minutes"),
            selected = sleepMinutes,
            onDismiss = { sleepDialog = false },
            onSelect = {
                app.playerManager.setSleepTimer(it)
                sleepDialog = false
                onMessage(if (it == 0) "Sleep timer off" else "Sleep timer set for $it minutes")
            }
        )
    }

    if (queueDialog) {
        QueueDialog(
            queue = playback.queue,
            currentIndex = playback.currentIndex,
            onPlay = {
                app.playerManager.playQueueItem(it)
                queueDialog = false
            },
            onRemove = { app.playerManager.removeFromQueue(it) },
            onDismiss = { queueDialog = false }
        )
    }

    if (playlistDialog) {
        AddToPlaylistDialog(track = track, onDismiss = { playlistDialog = false })
    }
}

@Composable
private fun PlayerAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (active) Olive else IvoryDim,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) Olive else Muted,
            maxLines = 1
        )
    }
}

@Composable
private fun QueueDialog(
    queue: List<Track>,
    currentIndex: Int,
    onPlay: (Int) -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceHigh,
        title = { Text("Up next", style = MaterialTheme.typography.headlineMedium, color = Ivory) },
        text = {
            if (queue.isEmpty()) {
                Text("The queue is empty.", style = MaterialTheme.typography.bodyMedium, color = IvoryDim)
            } else {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    queue.forEachIndexed { index, track ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlay(index) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackArtwork(
                                track = track,
                                category = null,
                                size = 36.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (index == currentIndex) Olive else Ivory,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Remove",
                                style = MaterialTheme.typography.labelSmall,
                                color = Muted,
                                modifier = Modifier
                                    .clickable { onRemove(track.id) }
                                    .padding(6.dp)
                            )
                        }
                        Hairline()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = Olive) }
        }
    )
}

@Composable
private fun <T> ChoiceListDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceHigh,
        title = { Text(title, style = MaterialTheme.typography.headlineMedium, color = Ivory) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (value == selected) Olive else Ivory,
                            modifier = Modifier.weight(1f)
                        )
                        if (value == selected) {
                            Icon(
                                SadaIcons.Check,
                                contentDescription = "Selected",
                                tint = Olive,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Hairline()
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = Olive) }
        }
    )
}

private fun trimSpeed(speed: Float): String =
    if (speed % 1f == 0f) speed.toInt().toString() else speed.toString().trimEnd('0').trimEnd('.')

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

private fun formatDate(epochMs: Long): String = runCatching {
    DateTimeFormatter.ofPattern("d MMM yyyy")
        .format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))
}.getOrDefault("")
