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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.sada.audio.content.CatalogDiscovery
import com.sada.audio.content.ContentCategory
import com.sada.audio.content.VerificationStatus
import com.sada.audio.domain.model.Track
import com.sada.audio.ui.components.BrandMark
import com.sada.audio.ui.components.CategoryLabel
import com.sada.audio.ui.components.CategoryTileArtwork
import com.sada.audio.ui.components.Hairline
import com.sada.audio.ui.components.HeroArtwork
import com.sada.audio.ui.components.SadaButton
import com.sada.audio.ui.components.SadaIcons
import com.sada.audio.ui.components.SectionHeader
import com.sada.audio.ui.components.TrackRow
import com.sada.audio.ui.components.VerifiedMark
import com.sada.audio.ui.theme.Champagne
import com.sada.audio.ui.theme.Ink
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import kotlinx.coroutines.launch
import java.time.LocalTime

@Composable
fun HomeScreen(
    onOpenPlayer: () -> Unit,
    onCategory: (ContentCategory) -> Unit,
    onCreator: (String) -> Unit,
    onOpenPolicy: () -> Unit,
    onMessage: (String) -> Unit
) {
    val app = SadaApplication.from(LocalContext.current)
    val scope = rememberCoroutineScope()
    val records by app.registryRepository.records.collectAsStateWithLifecycle(emptyList())
    val history by app.musicRepository.getRecentlyPlayed(12).collectAsStateWithLifecycle(emptyList())
    val favorites by app.musicRepository.getFavorites().collectAsStateWithLifecycle(emptyList())
    val playback by app.playerManager.playbackState.collectAsStateWithLifecycle()

    val approved = remember(records) {
        records.filter { it.status == VerificationStatus.APPROVED }
    }
    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }
    val approvedHistory = remember(history, approved) {
        val ids = approved.map { it.recordingId }.toSet()
        history.filter { it.id in ids }.distinctBy { it.id }
    }

    val featured = remember(playback.currentTrack, approvedHistory, approved) {
        val current = playback.currentTrack
        when {
            current != null && approved.any { it.recordingId == current.id } -> current
            approvedHistory.isNotEmpty() -> approvedHistory.first()
            else -> approved.firstOrNull()?.let { app.registryRepository.toTrack(it) }
        }
    }
    val featuredCategory = featured?.let { app.gateway.categoryOf(it.id) }

    val trendingTracks = remember(records, approvedHistory) {
        CatalogDiscovery.trending(
            records = records,
            recentlyPlayedIds = approvedHistory.map { it.id },
            limit = 10
        ).map(app.registryRepository::toTrack)
    }

    val recentlyVerified = remember(records) {
        CatalogDiscovery.recentlyAdded(records, 8).map(app.registryRepository::toTrack)
    }
    val queue = remember(recentlyVerified, featured) {
        (listOfNotNull(featured) + recentlyVerified).distinctBy { it.id }
    }

    fun start(track: Track) {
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
                        text = "AN AUDIO SPACE FOR THE SOUL",
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted
                    )
                }
                Spacer(Modifier.height(34.dp))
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
                    text = "A reviewed collection of naat, nasheed, Qur'an, hamd and manqabat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryDim
                )
                Spacer(Modifier.height(22.dp))
            }
        }

        if (featured != null) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(268.dp)
                            .clip(RoundedCornerShape(10.dp))
                    ) {
                        HeroArtwork(
                            track = featured,
                            category = featuredCategory,
                            modifier = Modifier.fillMaxSize()
                        )
                        Column(
                            Modifier
                                .align(Alignment.BottomStart)
                                .padding(18.dp)
                        ) {
                            VerifiedMark()
                            Spacer(Modifier.height(7.dp))
                            Text(
                                text = featured.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = Ivory,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = featured.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = IvoryDim
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SadaButton(
                                    label = if (playback.currentTrack?.id == featured.id && playback.isPlaying) "Playing" else "Listen",
                                    onClick = {
                                        if (playback.currentTrack?.id == featured.id) {
                                            onOpenPlayer()
                                        } else {
                                            start(featured)
                                        }
                                    },
                                    icon = SadaIcons.Play
                                )
                                if (featuredCategory != null) {
                                    Spacer(Modifier.width(14.dp))
                                    Text(
                                        text = featuredCategory.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Champagne
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (approvedHistory.isNotEmpty()) {
            item {
                Spacer(Modifier.height(34.dp))
                SectionHeader(title = "Trending reviewed")
                Text(
                    text = "From your listening, then the newest verified reviews.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(trendingTracks, key = { it.id }) { track ->
                        RecentCard(
                            track = track,
                            category = app.gateway.categoryOf(track.id),
                            onClick = { start(track) }
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(34.dp))
            SectionHeader(title = "Browse")
            Spacer(Modifier.height(14.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(ContentCategory.entries, key = { it.key }) { category ->
                    CategoryTile(
                        category = category,
                        count = approved.count { it.category == category },
                        onClick = { onCategory(category) }
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(34.dp))
            SectionHeader(
                title = "Recently reviewed",
                actionLabel = "Policy",
                onAction = onOpenPolicy
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Only recordings with an approved review appear here.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        items(recentlyVerified, key = { it.id }) { track ->
            val record = approved.firstOrNull { it.recordingId == track.id }
            TrackRow(
                track = track,
                category = record?.category,
                isFavorite = track.id in favoriteIds,
                isCurrent = playback.currentTrack?.id == track.id,
                isPlaying = playback.isPlaying,
                offlineGranted = record?.offlinePermission?.name == "GRANTED",
                onPlay = { start(track) },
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
        }

        item {
            Spacer(Modifier.height(22.dp))
            Hairline(Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(22.dp))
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
                        text = "Every recording is reviewed.",
                        style = MaterialTheme.typography.titleMedium,
                        color = Ivory
                    )
                    Text(
                        text = "Read how verification and corrections work.",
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

private fun greeting(): String {
    val hour = LocalTime.now().hour
    return when (hour) {
        in 5..11 -> "Good morning."
        in 12..16 -> "Good afternoon."
        in 17..21 -> "Good evening."
        else -> "Peaceful night."
    }
}

@Composable
private fun RecentCard(track: Track, category: ContentCategory?, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(132.dp)
            .clickable(onClick = onClick)
    ) {
        HeroArtwork(
            track = track,
            category = category,
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
            corner = 8.dp
        )
        Spacer(Modifier.height(9.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleMedium,
            color = Ivory,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track.artist,
            style = MaterialTheme.typography.labelMedium,
            color = Muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CategoryTile(category: ContentCategory, count: Int, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(150.dp)
            .height(104.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        CategoryTileArtwork(category = category, modifier = Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.4f to Ink.copy(alpha = 0f),
                        1f to Ink.copy(alpha = 0.72f)
                    )
                )
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Text(
                text = category.label,
                style = MaterialTheme.typography.titleMedium,
                color = Ivory,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            CategoryLabel(text = "$count approved")
        }
    }
}
