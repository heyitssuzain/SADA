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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.sada.audio.content.ContentCategory
import com.sada.audio.domain.model.Track
import com.sada.audio.ui.components.BrandMark
import com.sada.audio.ui.components.CategoryLabel
import com.sada.audio.ui.components.Hairline
import com.sada.audio.ui.components.HeroArtwork
import com.sada.audio.ui.components.InlineNotice
import com.sada.audio.ui.components.SadaButton
import com.sada.audio.ui.components.SadaIcons
import com.sada.audio.ui.components.SectionHeader
import com.sada.audio.ui.theme.Champagne
import com.sada.audio.ui.theme.Ink
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import com.sada.audio.ui.theme.SurfaceHigh
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime

@Composable
fun HomeScreen(
    onOpenPlayer: () -> Unit,
    onCategory: (ContentCategory) -> Unit,
    onCreator: (String) -> Unit,
    onSearch: () -> Unit,
    onOpenPolicy: () -> Unit,
    onMessage: (String) -> Unit
) {
    val app = SadaApplication.from(LocalContext.current)
    val scope = rememberCoroutineScope()
    val records by app.registryRepository.records.collectAsStateWithLifecycle(emptyList())
    val history by app.musicRepository.getRecentlyPlayed(30).collectAsStateWithLifecycle(emptyList())
    val playback by app.playerManager.playbackState.collectAsStateWithLifecycle()
    val homeFeed by app.homeDiscoveryRepository.feed.collectAsStateWithLifecycle()
    val reducedMotion by app.preferences.isReducedMotion.collectAsStateWithLifecycle(false)

    val playableHistory = remember(history, records) {
        app.gateway.evaluate(history).approved
    }
    val continueTracks = remember(playback.currentTrack, playableHistory) {
        (listOfNotNull(playback.currentTrack?.takeIf { app.gateway.isPlayable(it) }) + playableHistory)
            .distinctBy { it.id }
            .take(6)
    }

    val feed = homeFeed
    val hero = feed.hero
    val pagerState = rememberPagerState(pageCount = { maxOf(hero.size, 1) })
    val heroQueue = remember(hero) { hero }

    LaunchedEffect(Unit) {
        app.homeDiscoveryRepository.load()
    }

    LaunchedEffect(hero.size) {
        if (hero.isEmpty()) return@LaunchedEffect
        if (pagerState.currentPage >= hero.size) pagerState.scrollToPage(0)
    }

    LaunchedEffect(hero.size, reducedMotion) {
        if (reducedMotion || hero.size <= 1) return@LaunchedEffect
        while (true) {
            delay(6_500)
            if (!pagerState.isScrollInProgress) {
                val next = (pagerState.currentPage + 1) % hero.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    fun start(track: Track, queue: List<Track> = listOf(track)) {
        app.playerManager.playTrack(track, queue)
        onOpenPlayer()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandMark(size = 22.dp, tint = Champagne)
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = "SADA",
                        style = MaterialTheme.typography.labelLarge,
                        color = Ivory,
                        letterSpacing = 4.2.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "ISLAMIC AUDIO DISCOVERY",
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted
                    )
                }
                Spacer(Modifier.height(30.dp))
                Text(
                    text = greeting(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryDim
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Listen slowly.",
                    style = MaterialTheme.typography.displayMedium,
                    color = Ivory
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Live discovery across naat, nasheed, Qur'an, manqabat and Islamic speech.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryDim
                )
                Spacer(Modifier.height(20.dp))
            }
        }

        if (hero.isNotEmpty()) {
            item {
                Column {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        pageSpacing = 12.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) { page ->
                        val track = hero[page]
                        HeroCard(
                            track = track,
                            category = app.gateway.categoryOf(track),
                            isCurrent = playback.currentTrack?.id == track.id,
                            isPlaying = playback.isPlaying,
                            onPlay = {
                                if (playback.currentTrack?.id == track.id) onOpenPlayer()
                                else start(track, heroQueue)
                            },
                            onOpen = {
                                if (playback.currentTrack?.id == track.id) onOpenPlayer()
                                else start(track, heroQueue)
                            }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PagerDots(
                            count = hero.size,
                            current = pagerState.currentPage,
                            onSelect = { scope.launch { pagerState.animateScrollToPage(it) } }
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = if (feed.fromCache) "CACHED DISCOVERIES" else "LIVE DISCOVERY",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted
                        )
                    }
                }
            }
        } else if (feed.loading) {
            item { HeroSkeleton() }
        } else {
            item {
                Box(Modifier.padding(horizontal = 20.dp)) {
                    InlineNotice(
                        text = feed.error ?: "No clear Islamic audio discoveries yet. Try again in a moment.",
                        accent = false
                    )
                }
                TextButton(
                    onClick = { scope.launch { app.homeDiscoveryRepository.refresh() } },
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) { Text("Refresh discoveries", color = Olive) }
            }
        }

        if (feed.error != null && hero.isNotEmpty()) {
            item {
                InlineNotice(
                    text = feed.error ?: "",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    accent = false
                )
            }
        }

        item {
            Spacer(Modifier.height(18.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onSearch)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    SadaIcons.Search,
                    contentDescription = null,
                    tint = Muted,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Search the live Islamic audio index",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        feed.rails.forEach { rail ->
            if (rail.tracks.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(30.dp))
                    SectionHeader(
                        title = rail.title,
                        actionLabel = "View all",
                        onAction = {
                            rail.category?.let(onCategory) ?: onSearch()
                        }
                    )
                    Text(
                        text = rail.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(rail.tracks, key = { it.id }) { track ->
                            DiscoveryCard(
                                track = track,
                                category = app.gateway.categoryOf(track),
                                onClick = { start(track, rail.tracks) }
                            )
                        }
                    }
                }
            }
        }

        if (continueTracks.isNotEmpty()) {
            item {
                Spacer(Modifier.height(30.dp))
                SectionHeader(title = "Continue Listening")
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(continueTracks, key = { "continue_${it.id}" }) { track ->
                        DiscoveryCard(
                            track = track,
                            category = app.gateway.categoryOf(track),
                            onClick = { start(track, continueTracks) }
                        )
                    }
                }
            }
        }

        if (playableHistory.isNotEmpty()) {
            item {
                Spacer(Modifier.height(30.dp))
                SectionHeader(title = "Recently Played")
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(playableHistory.take(12), key = { "played_${it.id}" }) { track ->
                        DiscoveryCard(
                            track = track,
                            category = app.gateway.categoryOf(track),
                            onClick = { start(track, playableHistory) }
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(24.dp))
            Hairline(Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenPolicy)
                    .padding(horizontal = 20.dp),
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
                        text = "Metadata-filtered, not blindly labelled.",
                        style = MaterialTheme.typography.titleMedium,
                        color = Ivory
                    )
                    Text(
                        text = "Read what ALLOW, REVIEW and BLOCK mean.",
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
private fun HeroCard(
    track: Track,
    category: ContentCategory?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onOpen: () -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(344.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpen)
    ) {
        HeroArtwork(
            track = track,
            category = category,
            modifier = Modifier.fillMaxSize(),
            corner = 12.dp
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.2f to Ink.copy(alpha = 0.04f),
                        1f to Ink.copy(alpha = 0.95f)
                    )
                )
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(18.dp)
        ) {
            Text(
                text = "POPULAR DISCOVERY",
                style = MaterialTheme.typography.labelSmall,
                color = Champagne,
                letterSpacing = 1.6.sp
            )
            Spacer(Modifier.height(7.dp))
            Text(
                text = track.title,
                style = MaterialTheme.typography.headlineLarge,
                color = Ivory,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = IvoryDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SadaButton(
                    label = if (isCurrent && isPlaying) "Playing" else "Play",
                    onClick = onPlay,
                    icon = SadaIcons.Play
                )
                Spacer(Modifier.width(12.dp))
                if (category != null) {
                    CategoryLabel(text = category.label)
                }
                if (track.durationSeconds > 0) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = track.formattedDuration,
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted
                    )
                }
            }
        }
    }
}

@Composable
private fun PagerDots(count: Int, current: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { index ->
            Box(
                Modifier
                    .size(if (index == current) 7.dp else 5.dp)
                    .clip(CircleShape)
                    .background(if (index == current) Olive else Muted.copy(alpha = 0.45f))
                    .clickable { onSelect(index) }
            )
        }
    }
}

@Composable
private fun DiscoveryCard(
    track: Track,
    category: ContentCategory?,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(146.dp)
            .clickable(onClick = onClick)
    ) {
        HeroArtwork(
            track = track,
            category = category,
            modifier = Modifier
                .fillMaxWidth()
                .height(146.dp),
            corner = 8.dp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleMedium,
            color = Ivory,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = track.artist,
            style = MaterialTheme.typography.labelMedium,
            color = Muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (category != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = category.label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Olive
            )
        }
    }
}

@Composable
private fun HeroSkeleton() {
    Column(Modifier.padding(horizontal = 20.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(344.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceHigh)
        )
        Spacer(Modifier.height(12.dp))
        Box(Modifier.width(90.dp).height(6.dp).clip(CircleShape).background(SurfaceHigh))
        Spacer(Modifier.height(30.dp))
        Box(Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(4.dp)).background(SurfaceHigh))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(3) {
                Box(
                    Modifier
                        .width(146.dp)
                        .height(146.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceHigh)
                )
            }
        }
    }
}

private fun greeting(): String {
    val hour = LocalTime.now().hour
    return when (hour) {
        in 5..11 -> "Good morning."
        in 12..16 -> "Good afternoon."
        in 17..21 -> "Good evening."
        else -> "Peaceful night."
    }
}