package com.sada.audio.ui.screens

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sada.audio.SadaApplication
import com.sada.audio.content.CatalogDiscovery
import com.sada.audio.content.ContentCategory
import com.sada.audio.content.DiscoveryLane
import com.sada.audio.content.VerificationStatus
import com.sada.audio.ui.components.CategoryLabel
import com.sada.audio.ui.components.CategoryTileArtwork
import com.sada.audio.ui.components.Hairline
import com.sada.audio.ui.components.SadaHeader
import com.sada.audio.ui.components.SadaIcons
import com.sada.audio.ui.components.SectionHeader
import com.sada.audio.ui.components.VerifiedMark
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive

@Composable
fun ExploreScreen(
    onCategory: (ContentCategory) -> Unit,
    onCreator: (String) -> Unit,
    onSearch: () -> Unit,
    onOpenPolicy: () -> Unit
) {
    val app = SadaApplication.from(LocalContext.current)
    val records by app.registryRepository.records.collectAsStateWithLifecycle(emptyList())
    val approved = remember(records) { records.filter { it.status == VerificationStatus.APPROVED } }
    val creators = remember(approved) {
        approved.groupingBy { it.creator }.eachCount().toList().sortedByDescending { it.second }
    }
    val recentlyReviewed = remember(records) { CatalogDiscovery.recentlyAdded(records, 6) }
    val arabic = remember(records) { CatalogDiscovery.byLanguage(records, "ar", 4) }
    val urdu = remember(records) { CatalogDiscovery.byLanguage(records, "ur", 4) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 30.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                SadaHeader(
                    title = "Explore",
                    eyebrow = "The reviewed collection",
                    subtitle = "Eight categories, one editorial standard."
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onSearch)
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        SadaIcons.Search,
                        contentDescription = null,
                        tint = Muted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Search the registry or discover online",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted,
                        modifier = Modifier.weight(1f)
                    )
                }
                Hairline()
                Spacer(Modifier.height(16.dp))
            }
        }

        items(ContentCategory.entries, key = { it.key }) { category ->
            CategoryBlock(
                category = category,
                approvedCount = approved.count { it.category == category },
                onClick = { onCategory(category) }
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Spacer(Modifier.height(22.dp))
                SectionHeader(title = "Discovery lanes")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Language-aware search plans across naat, nasheed, Quran, bayan, podcasts and more.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
                Spacer(Modifier.height(10.dp))
                DiscoveryLane.entries.chunked(2).forEach { pair ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { lane ->
                            Text(
                                text = lane.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = Olive,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { onCategory(lane.category) }
                                    .padding(vertical = 8.dp)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                SectionHeader(title = "Recently reviewed")
                Spacer(Modifier.height(6.dp))
                recentlyReviewed.forEach { record ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onCreator(record.creator) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(record.title, style = MaterialTheme.typography.titleSmall, color = Ivory)
                            Text(
                                "${record.creator} · ${record.category.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Muted
                            )
                        }
                        VerifiedMark()
                    }
                    Hairline()
                }
                Spacer(Modifier.height(18.dp))
                SectionHeader(title = "Arabic & Urdu")
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Arabic · ${arabic.size} recent reviewed recording${if (arabic.size == 1) "" else "s"}   |   Urdu · ${urdu.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryDim
                )
                Spacer(Modifier.height(8.dp))
                (arabic + urdu).distinctBy { it.recordingId }.take(6).forEach { record ->
                    Text(
                        text = "${record.title} — ${record.creator}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryDim,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onCreator(record.creator) }
                            .padding(vertical = 7.dp)
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Spacer(Modifier.height(22.dp))
                SectionHeader(title = "Voices")
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Reviewers are tied to a creator, not to a keyword.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                creators.forEach { (creator, count) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onCreator(creator) }
                            .padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = creator,
                                style = MaterialTheme.typography.titleMedium,
                                color = Ivory
                            )
                            Text(
                                text = "$count approved recording${if (count == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelMedium,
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
                    Hairline()
                }
                Spacer(Modifier.height(24.dp))
                Row(
                    Modifier.fillMaxWidth().clickable(onClick = onOpenPolicy),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VerifiedMark()
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "How verification works",
                        style = MaterialTheme.typography.labelLarge,
                        color = Olive
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Candidates never become playable through classification. A human review and a registry entry are required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
            }
        }
    }
}

@Composable
private fun CategoryBlock(
    category: ContentCategory,
    approvedCount: Int,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(166.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        CategoryTileArtwork(category = category, modifier = Modifier.fillMaxSize())
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(13.dp)
        ) {
            Text(
                text = category.label,
                style = MaterialTheme.typography.titleLarge,
                color = Ivory
            )
            Spacer(Modifier.height(2.dp))
            CategoryLabel(text = if (approvedCount == 0) "Awaiting review" else "$approvedCount approved")
            Spacer(Modifier.height(5.dp))
            Text(
                text = category.arabicLabel,
                style = MaterialTheme.typography.bodySmall.copy(
                    textDirection = androidx.compose.ui.text.style.TextDirection.Content
                ),
                color = IvoryDim
            )
        }
    }
}
