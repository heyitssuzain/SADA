package com.sada.audio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sada.audio.SadaApplication
import com.sada.audio.content.ChannelVideos
import com.sada.audio.content.IslamicAudioPreferences
import com.sada.audio.content.IslamicChannel
import com.sada.audio.domain.model.Track
import com.sada.audio.ui.components.ChannelArtwork
import com.sada.audio.ui.components.ClayCard
import com.sada.audio.ui.components.EmptyState
import com.sada.audio.ui.components.Hairline
import com.sada.audio.ui.components.InlineNotice
import com.sada.audio.ui.components.SadaButton
import com.sada.audio.ui.components.SadaIcons
import com.sada.audio.ui.components.TrackArtwork
import com.sada.audio.ui.components.VerifiedMark
import com.sada.audio.ui.components.claySurface
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import com.sada.audio.ui.theme.Sunflower
import com.sada.audio.ui.theme.SunflowerSoft
import com.sada.audio.ui.theme.Surface
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ChannelProfileScreen(
    channelId: String,
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit,
    onMessage: (String) -> Unit
) {
    val app = SadaApplication.from(LocalContext.current)
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val catalog by app.channelCatalogRepository.catalog.collectAsStateWithLifecycle()
    val prefs by app.audioPreferencesRepository.flow
        .collectAsStateWithLifecycle(IslamicAudioPreferences())
    val playback by app.playerManager.playbackState.collectAsStateWithLifecycle()
    val channel = remember(catalog, channelId) { app.channelCatalogRepository.channel(channelId) }
    val followed = channel?.let { prefs.isFollowed(it.channelId, it.name) } == true

    var videos by remember(channelId) { mutableStateOf<ChannelVideos?>(null) }
    var loading by remember(channelId) { mutableStateOf(true) }
    var error by remember(channelId) { mutableStateOf<String?>(null) }
    var extra by remember(channelId) { mutableStateOf(emptyList<Track>()) }
    var continuation by remember(channelId) { mutableStateOf<String?>(null) }
    var loadingMore by remember(channelId) { mutableStateOf(false) }
    var popularTab by remember(channelId) { mutableStateOf(false) }

    // Keyed on preferences as well as the channel: muting, blocking or excluding a category must
    // take effect the next time the listener returns here. The repository serves its cached page
    // and re-applies the filter, so this stays a local operation unless the cache has expired.
    LaunchedEffect(channelId, prefs) {
        app.channelCatalogRepository.load()
        extra = emptyList()
        val state = app.channelContentRepository.load(channelId)
        state.fold(
            onSuccess = {
                videos = it
                continuation = it.continuation
                error = it.error
            },
            onFailure = {
                videos = null
                continuation = null
                error = it.message ?: "Could not load this channel"
            }
        )
        loading = false
    }

    val shown = remember(videos, popularTab, extra) {
        val base = videos
        when {
            base == null -> emptyList()
            popularTab && base.popular.isNotEmpty() -> base.popular
            else -> (base.latest + extra).distinctBy { it.id }
        }
    }

    fun play(track: Track) {
        if (playback.currentTrack?.id == track.id) {
            app.playerManager.togglePlayPause()
        } else {
            app.playerManager.playTrack(track, shown.ifEmpty { listOf(track) })
        }
        onOpenPlayer()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 30.dp)
    ) {
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        SadaIcons.ChevronLeft,
                        contentDescription = "Back",
                        tint = Ivory,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                if (channel != null) {
                    IconButton(onClick = {
                        scope.launch {
                            app.audioPreferencesRepository.follow(channel, !followed)
                            onMessage(if (!followed) "Following ${channel.name}" else "Removed ${channel.name}")
                        }
                    }) {
                        Icon(
                            if (followed) SadaIcons.Check else SadaIcons.Plus,
                            contentDescription = if (followed) "Following" else "Follow",
                            tint = Olive,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (channel == null) {
            item {
                EmptyState(
                    title = "Channel not found",
                    message = "This channel is not in the verified directory on this build.",
                    icon = SadaIcons.Lock,
                    actionLabel = "Go back",
                    onAction = onBack
                )
            }
        } else {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    ChannelArtwork(channel = channel, size = 104.dp)
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.headlineLarge,
                            color = Ivory,
                            modifier = Modifier.weight(1f)
                        )
                        if (channel.verified) VerifiedMark()
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = channel.displayHandle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = listOfNotNull(
                            channel.categoryType.label,
                            languageLabel(channel.language),
                            channel.country.takeIf { it.isNotBlank() }
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                    Spacer(Modifier.height(16.dp))
                    Row {
                        SadaButton(
                            label = if (followed) "Following" else "Follow",
                            onClick = {
                                scope.launch {
                                    app.audioPreferencesRepository.follow(channel, !followed)
                                }
                            },
                            filled = !followed,
                            icon = if (followed) SadaIcons.Check else SadaIcons.Plus
                        )
                        Spacer(Modifier.width(10.dp))
                        SadaButton(
                            label = "Open on YouTube",
                            onClick = {
                                val url = channel.url.ifBlank {
                                    "https://www.youtube.com/channel/${channel.channelId}"
                                }
                                runCatching { uriHandler.openUri(url) }
                                    .onFailure { onMessage("Could not open YouTube") }
                            },
                            filled = false
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Hairline()
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (popularTab) "Popular uploads" else "Recent uploads",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Ivory,
                            modifier = Modifier.weight(1f)
                        )
                        if (videos?.popular?.isNotEmpty() == true) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TabPill("Recent", !popularTab) { popularTab = false }
                                TabPill("Popular", popularTab) { popularTab = true }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (popularTab) {
                            "Ordered by the view count the provider returned."
                        } else {
                            "Latest recordings from this official channel."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }

            if (loading) {
                item {
                    Text(
                        text = "Loading recordings…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                    )
                }
            } else if (shown.isEmpty()) {
                item {
                    InlineNotice(
                        text = error ?: "No playable uploads passed the metadata filter for this channel.",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }
            } else {
                items(shown, key = { it.id }) { track ->
                    ChannelRecording(
                        track = track,
                        isCurrent = playback.currentTrack?.id == track.id,
                        isPlaying = playback.isPlaying,
                        onClick = { play(track) }
                    )
                }
            }

            if (error != null && shown.isNotEmpty()) {
                item {
                    InlineNotice(
                        text = error.orEmpty(),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }
            }

            if (!popularTab && continuation != null) {
                item {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        SadaButton(
                            label = if (loadingMore) "Loading…" else "Load more",
                            onClick = {
                                if (loadingMore) return@SadaButton
                                val token = continuation ?: return@SadaButton
                                loadingMore = true
                                scope.launch {
                                    app.channelContentRepository.loadMore(channelId, token).fold(
                                        onSuccess = { page ->
                                            extra = (extra + page.tracks).distinctBy { it.id }
                                            continuation = page.continuation
                                        },
                                        onFailure = {
                                            onMessage(it.message ?: "Could not load more recordings")
                                        }
                                    )
                                    loadingMore = false
                                }
                            },
                            filled = false
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(22.dp))
                Hairline(Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Verification covers this exact official channel, not every upload's content.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    }
}

@Composable
private fun ChannelRecording(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            TrackArtwork(track = track, category = null, size = 56.dp)
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(26.dp)
                    .background(
                        if (isCurrent) Sunflower.copy(alpha = 0.92f) else SunflowerSoft.copy(alpha = 0.9f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isCurrent && isPlaying) SadaIcons.Pause else SadaIcons.Play,
                    contentDescription = null,
                    tint = Ivory,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = Ivory,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = listOfNotNull(
                    track.publishedText,
                    track.viewCount?.takeIf { it > 0 }?.let { formatViews(it) }
                ).joinToString(" · ").ifBlank { track.artist },
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TabPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .claySurface(
                shape = CircleShape,
                background = if (selected) Sunflower else Surface,
                elevation = 2.dp
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Ivory)
    }
}

private fun formatViews(value: Long): String =
    if (value >= 1_000_000) String.format(Locale.US, "%.1fM views", value / 1_000_000.0)
    else if (value >= 1_000) String.format(Locale.US, "%.1fK views", value / 1_000.0)
    else "$value views"
