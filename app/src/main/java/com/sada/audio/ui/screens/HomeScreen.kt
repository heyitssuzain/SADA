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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sada.audio.SadaApplication
import com.sada.audio.content.ChannelCategory
import com.sada.audio.content.ContentCategory
import com.sada.audio.content.DiscoveryLane
import com.sada.audio.content.IslamicAudioPreferences
import com.sada.audio.content.IslamicChannel
import com.sada.audio.domain.model.Track
import com.sada.audio.ui.components.BrandMark
import com.sada.audio.ui.components.ChannelArtwork
import com.sada.audio.ui.components.ClayCard
import com.sada.audio.ui.components.ClayStat
import com.sada.audio.ui.components.Hairline
import com.sada.audio.ui.components.InlineNotice
import com.sada.audio.ui.components.SadaButton
import com.sada.audio.ui.components.SadaIcons
import com.sada.audio.ui.components.SectionHeader
import com.sada.audio.ui.components.TrackArtwork
import com.sada.audio.ui.components.VerifiedMark
import com.sada.audio.ui.components.claySurface
import com.sada.audio.ui.theme.Ink
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import com.sada.audio.ui.theme.Sunflower
import com.sada.audio.ui.theme.SunflowerSoft
import com.sada.audio.ui.theme.Surface
import kotlinx.coroutines.launch

/**
 * Home is a short, warm listening desk: one featured artist, four live shelves, the channels
 * the listener follows and the last recordings they opened. No invented rankings.
 */
@Composable
fun HomeScreen(
    onOpenPlayer: () -> Unit,
    onCategory: (ContentCategory) -> Unit,
    onCreator: (String) -> Unit,
    onChannel: (String) -> Unit,
    onSearch: () -> Unit,
    onOpenPolicy: () -> Unit,
    onPreferences: () -> Unit,
    onMessage: (String) -> Unit
) {
    val app = SadaApplication.from(LocalContext.current)
    val scope = rememberCoroutineScope()
    val history by app.musicRepository.getRecentlyPlayed(20).collectAsStateWithLifecycle(emptyList())
    val playback by app.playerManager.playbackState.collectAsStateWithLifecycle()
    val feed by app.homeDiscoveryRepository.feed.collectAsStateWithLifecycle()
    val featured by app.featuredArtistRepository.state.collectAsStateWithLifecycle()
    val directory by app.channelCatalogRepository.catalog.collectAsStateWithLifecycle()
    val followed by app.audioPreferencesRepository.followedChannels
        .collectAsStateWithLifecycle(emptyList())
    val prefs by app.audioPreferencesRepository.flow
        .collectAsStateWithLifecycle(IslamicAudioPreferences())

    val recentTracks = remember(history) {
        history.distinctBy { it.id }.take(10)
    }

    LaunchedEffect(Unit) {
        app.channelCatalogRepository.load()
        app.featuredArtistRepository.load()
    }
    LaunchedEffect(Unit) {
        app.homeDiscoveryRepository.load()
    }
    LaunchedEffect(prefs) {
        app.homeDiscoveryRepository.reapplyPreferences()
        app.featuredArtistRepository.reapplyPreferences()
    }

    val featuredChannel = featured.channel
    val featuredVisible = featuredChannel != null &&
        !prefs.isBlocked(featuredChannel.channelId) &&
        !prefs.isDisabled(featuredChannel.channelId) &&
        prefs.isCategoryEnabled(featuredLaneKey(featuredChannel.categoryType))

    fun start(track: Track, queue: List<Track>) {
        if (playback.currentTrack?.id == track.id) {
            app.playerManager.togglePlayPause()
        } else {
            app.playerManager.playTrack(track, queue.ifEmpty { listOf(track) })
        }
        onOpenPlayer()
    }

    val shelves = remember(feed.rails) {
        val priority = listOf("naat", "nasheed", "bayan", "quran", "hamd_durood", "manqabat")
        val ordered = priority.mapNotNull { key -> feed.rails.firstOrNull { it.key == key } } +
            feed.rails.filter { it.key !in priority }
        ordered.filter { it.tracks.isNotEmpty() }.take(5)
    }
    val scholars = remember(directory, prefs) {
        directory.channels.filter {
            it.categoryType == ChannelCategory.SCHOLAR &&
                !prefs.isBlocked(it.channelId) &&
                !prefs.isDisabled(it.channelId) &&
                prefs.isCategoryEnabled(DiscoveryLane.LECTURE.key)
        }.take(10)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 30.dp)
    ) {
        item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandMark(size = 24.dp, tint = Olive)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "SADA",
                        style = MaterialTheme.typography.labelLarge,
                        color = Ivory,
                        letterSpacing = 4.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier
                            .claySurface(shape = CircleShape, background = Sunflower, elevation = 4.dp)
                            .clickable(onClick = onSearch)
                            .padding(10.dp)
                    ) {
                        Icon(
                            SadaIcons.Search,
                            contentDescription = "Search",
                            tint = Ivory,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.height(34.dp))
                Text(
                    text = "Assalamu alaikum",
                    style = MaterialTheme.typography.labelMedium,
                    color = Muted
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Listen slowly.",
                    style = MaterialTheme.typography.displayMedium,
                    color = Ivory
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Naat, nasheed, Qur'an and reminders — chosen for this moment.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryDim
                )
            }
        }

        // Featured artist
        item {
            Spacer(Modifier.height(26.dp))
            if (featuredChannel != null && featuredVisible) {
                FeaturedArtistCard(
                    channel = featuredChannel,
                    state = featured,
                    followed = prefs.isFollowed(featuredChannel.channelId, featuredChannel.name),
                    playingId = playback.currentTrack?.id,
                    onFollow = {
                        scope.launch {
                            app.audioPreferencesRepository.follow(
                                featuredChannel,
                                !prefs.isFollowed(featuredChannel.channelId, featuredChannel.name)
                            )
                        }
                    },
                    onOpen = { onChannel(featuredChannel.channelId) },
                    onPlay = { track -> start(track, featured.recent) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            } else if (featured.loading) {
                FeaturedSkeleton(Modifier.padding(horizontal = 20.dp))
            }
        }

        if (feed.error != null && feed.hero.isEmpty()) {
            item {
                InlineNotice(
                    text = feed.error.orEmpty(),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                )
            }
        }

        // Followed channels
        if (followed.isNotEmpty()) {
            item {
                Spacer(Modifier.height(30.dp))
                SectionHeader(
                    title = "Your channels",
                    actionLabel = "Manage",
                    onAction = onPreferences
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(followed.take(12), key = { "followed_${it.channelId}" }) { channel ->
                        FollowedChannel(channel = channel, onClick = { onChannel(channel.channelId) })
                    }
                }
            }
        }

        // Scholars
        if (scholars.isNotEmpty()) {
            item {
                Spacer(Modifier.height(30.dp))
                SectionHeader(
                    title = "Scholars",
                    actionLabel = "Manage",
                    onAction = { onPreferences() }
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(scholars, key = { "scholar_${it.channelId}" }) { channel ->
                        FollowedChannel(channel = channel, onClick = { onChannel(channel.channelId) })
                    }
                }
            }
        }

        // Shelves
        shelves.forEach { rail ->
            item {
                Spacer(Modifier.height(30.dp))
                SectionHeader(
                    title = shelfTitle(rail.key, rail.title),
                    actionLabel = "View all",
                    onAction = { rail.category?.let(onCategory) ?: onSearch() }
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(rail.tracks, key = { "${rail.key}_${it.id}" }) { track ->
                        TrackCard(
                            track = track,
                            category = app.gateway.categoryOf(track),
                            isCurrent = playback.currentTrack?.id == track.id,
                            isPlaying = playback.isPlaying,
                            onClick = { start(track, rail.tracks) }
                        )
                    }
                }
            }
        }

        if (recentTracks.isNotEmpty()) {
            item {
                Spacer(Modifier.height(30.dp))
                SectionHeader(title = "Recently played")
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(recentTracks, key = { "recent_${it.id}" }) { track ->
                        TrackCard(
                            track = track,
                            category = app.gateway.categoryOf(track),
                            isCurrent = playback.currentTrack?.id == track.id,
                            isPlaying = playback.isPlaying,
                            onClick = { start(track, recentTracks) }
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(28.dp))
            Hairline(Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenPolicy)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    SadaIcons.Shield,
                    contentDescription = null,
                    tint = Olive,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Verified channels, metadata-filtered audio.",
                        style = MaterialTheme.typography.titleMedium,
                        color = Ivory
                    )
                    Text(
                        text = "Read how approval works.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
                Icon(
                    SadaIcons.ChevronLeft,
                    contentDescription = null,
                    tint = Muted,
                    modifier = Modifier
                        .size(16.dp)
                        .rotate(180f)
                )
            }
        }
    }
}

@Composable
private fun FeaturedArtistCard(
    channel: IslamicChannel,
    state: com.sada.audio.content.FeaturedArtistState,
    followed: Boolean,
    playingId: String?,
    onFollow: () -> Unit,
    onOpen: () -> Unit,
    onPlay: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    ClayCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        background = Surface,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChannelArtwork(channel = channel, size = 76.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Featured artist",
                    style = MaterialTheme.typography.labelSmall,
                    color = Olive
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Ivory,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = channel.displayHandle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (channel.verified) {
                Icon(
                    SadaIcons.Verified,
                    contentDescription = "Verified",
                    tint = Olive,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val latest = state.recent.firstOrNull() ?: state.popular.firstOrNull()
            if (latest != null) {
                SadaButton(
                    label = if (playingId == latest.id) "Open player" else "Play latest",
                    onClick = { onPlay(latest) },
                    icon = SadaIcons.Play
                )
            }
            Spacer(Modifier.width(10.dp))
            SadaButton(
                label = if (followed) "Following" else "Follow",
                onClick = onFollow,
                filled = false,
                icon = if (followed) SadaIcons.Check else SadaIcons.Plus
            )
        }

        if (state.recent.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Hairline()
            state.recent.take(3).forEach { track ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen() }
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SunflowerSoft)
                            .clickable { onPlay(track) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (playingId == track.id) SadaIcons.Pause else SadaIcons.Play,
                            contentDescription = null,
                            tint = Ivory,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Ivory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.publishedText ?: track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (state.error != null) {
            Text(
                text = state.error.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "View all recordings",
            style = MaterialTheme.typography.labelLarge,
            color = Olive,
            modifier = Modifier
                .clickable(onClick = onOpen)
                .padding(vertical = 6.dp)
        )
    }
}

@Composable
private fun FollowedChannel(channel: IslamicChannel, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(86.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ChannelArtwork(channel = channel, size = 66.dp)
        Spacer(Modifier.height(7.dp))
        Text(
            text = channel.name,
            style = MaterialTheme.typography.labelMedium,
            color = Ivory,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TrackCard(
    track: Track,
    category: ContentCategory?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .width(146.dp)
            .claySurface(shape = shape, background = Surface, elevation = 6.dp)
            .clickable(onClick = onClick)
            .padding(9.dp)
    ) {
        Box {
            TrackArtwork(
                track = track,
                category = category,
                size = 128.dp,
                modifier = Modifier.clip(RoundedCornerShape(16.dp))
            )
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (isCurrent) Sunflower else SunflowerSoft.copy(alpha = 0.95f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isCurrent && isPlaying) SadaIcons.Pause else SadaIcons.Play,
                    contentDescription = null,
                    tint = Ivory,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleMedium,
            color = Ivory,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.height(40.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = track.artist,
            style = MaterialTheme.typography.bodySmall,
            color = Muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** The discovery lane a directory channel belongs to, used to honour category toggles. */
private fun featuredLaneKey(category: ChannelCategory): String = when (category) {
    ChannelCategory.RECITER -> DiscoveryLane.NAAT.key
    ChannelCategory.NASHEED -> DiscoveryLane.NASHEED_URDU.key
    ChannelCategory.QURAN -> DiscoveryLane.QURAN.key
    ChannelCategory.SCHOLAR, ChannelCategory.ORGANIZATION -> DiscoveryLane.LECTURE.key
}

private fun shelfTitle(key: String, fallback: String): String = when (key) {
    "naat" -> "Trending Naats"
    "nasheed" -> "Popular Nasheeds"
    "bayan" -> "Speeches & reminders"
    "quran" -> "Quran"
    "hamd_durood" -> "Hamd & Durood"
    "manqabat" -> "Manqabat"
    else -> fallback
}

@Composable
private fun FeaturedSkeleton(modifier: Modifier = Modifier) {    Column(
        modifier = modifier
            .fillMaxWidth()
            .claySurface(shape = RoundedCornerShape(30.dp), background = Surface)
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(SunflowerSoft)
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text("Featured artist", style = MaterialTheme.typography.labelSmall, color = Olive)
                Spacer(Modifier.height(8.dp))
                Text("Hafiz Tahir Qadri", style = MaterialTheme.typography.headlineMedium, color = Ivory)
                Spacer(Modifier.height(4.dp))
                Text("Loading recordings…", style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
    }
}
