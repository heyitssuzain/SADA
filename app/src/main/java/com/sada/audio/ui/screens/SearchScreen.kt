package com.sada.audio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sada.audio.SadaApplication
import com.sada.audio.content.ContentCategory
import com.sada.audio.content.DiscoveryLane
import com.sada.audio.content.IslamicChannel
import com.sada.audio.content.IslamicContentGateway
import com.sada.audio.content.ReviewSubmission
import com.sada.audio.content.SadaSearchRepository
import com.sada.audio.ui.components.CandidateRow
import com.sada.audio.ui.components.CategoryFilter
import com.sada.audio.ui.components.ChannelArtwork
import com.sada.audio.ui.components.EmptyState
import com.sada.audio.ui.components.Hairline
import com.sada.audio.ui.components.InlineNotice
import com.sada.audio.ui.components.SadaHeader
import com.sada.audio.ui.components.SadaIcons
import com.sada.audio.ui.components.SectionHeader
import com.sada.audio.ui.components.ThinProgress
import com.sada.audio.ui.components.TrackRow
import com.sada.audio.ui.theme.Hairline as HairlineColor
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import com.sada.audio.ui.theme.Surface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(
    onOpenPlayer: () -> Unit,
    onExplore: () -> Unit,
    onCreator: (String) -> Unit,
    onChannel: (String) -> Unit,
    onOpenPolicy: () -> Unit,
    onMessage: (String) -> Unit
) {
    val app = SadaApplication.from(LocalContext.current)
    val favorites by app.musicRepository.getFavorites().collectAsStateWithLifecycle(emptyList())
    val recentSearches by app.preferences.recentSearches.collectAsStateWithLifecycle(emptyList())
    val playback by app.playerManager.playbackState.collectAsStateWithLifecycle()
    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }
    val scope = rememberCoroutineScope()

    var query by rememberSaveable { mutableStateOf("") }
    var categoryKey by rememberSaveable { mutableStateOf<String?>(null) }
    var laneKey by rememberSaveable { mutableStateOf<String?>(null) }
    var submitted by rememberSaveable { mutableStateOf("") }
    var submittedCategoryKey by rememberSaveable { mutableStateOf<String?>(null) }
    var nonce by remember { mutableIntStateOf(0) }
    var outcome by remember { mutableStateOf<SadaSearchRepository.Result?>(null) }
    var channelMatches by remember { mutableStateOf(emptyList<IslamicChannel>()) }
    var categoryMatches by remember { mutableStateOf(emptyList<ContentCategory>()) }
    var loading by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var suggestions by remember { mutableStateOf(emptyList<String>()) }
    var candidateInfo by remember { mutableStateOf<IslamicContentGateway.Candidate?>(null) }

    val category = ContentCategory.fromKey(categoryKey)
    val lane = DiscoveryLane.fromKey(laneKey)
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    fun submit(nextQuery: String = query, nextCategory: ContentCategory? = category) {
        submitted = nextQuery.trim()
        submittedCategoryKey = nextCategory?.key
        nonce++
        query = nextQuery
        suggestions = emptyList()
        keyboard?.hide()
        if (nextQuery.isNotBlank()) {
            scope.launch { app.preferences.addRecentSearch(nextQuery) }
        }
    }

    LaunchedEffect(submitted, submittedCategoryKey, laneKey, nonce) {
        if (submitted.isBlank() && submittedCategoryKey == null && laneKey == null) {
            outcome = null
            channelMatches = emptyList()
            categoryMatches = emptyList()
            error = null
            return@LaunchedEffect
        }
        loading = true
        error = null
        val result = app.globalSearchRepository.search(
            query = submitted,
            category = ContentCategory.fromKey(submittedCategoryKey),
            lane = DiscoveryLane.fromKey(laneKey)
        )
        outcome = result.recordings
        channelMatches = result.channels
        categoryMatches = result.categories
        error = result.recordings?.error
        loading = false
    }

    LaunchedEffect(query) {
        if (query.trim().length < 2 || query.trim() == submitted) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(260)
        suggestions = runCatching { app.searchRepository.suggestions(query) }
            .getOrDefault(emptyList())
            .distinct()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(bottom = 30.dp)
    ) {
        item {
            SadaHeader(
                title = "Search",
                eyebrow = "Discovery, gated",
                subtitle = "Strong Islamic metadata is playable. Ambiguous results stay out of the queue."
            )
            TextField(
                value = query,
                onValueChange = {
                    query = it
                    if (it.isBlank()) {
                        outcome = null
                        channelMatches = emptyList()
                        categoryMatches = emptyList()
                        submitted = ""
                        submittedCategoryKey = null
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .focusRequester(focusRequester),
                placeholder = {
                    Text("Naat, Qur'an, a reciter, a lecture…", color = Muted)
                },
                leadingIcon = {
                    Icon(SadaIcons.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            query = ""
                            submitted = ""
                            submittedCategoryKey = null
                            outcome = null
                            channelMatches = emptyList()
                            categoryMatches = emptyList()
                            suggestions = emptyList()
                        }) {
                            Icon(SadaIcons.Close, contentDescription = "Clear", tint = Muted, modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(6.dp),
                textStyle = MaterialTheme.typography.bodyLarge,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Surface,
                    unfocusedContainerColor = Surface,
                    disabledContainerColor = Surface,
                    focusedIndicatorColor = Olive,
                    unfocusedIndicatorColor = HairlineColor,
                    cursorColor = Olive,
                    focusedTextColor = Ivory,
                    unfocusedTextColor = Ivory
                )
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryFilter(label = "All", selected = category == null) {
                    categoryKey = null
                    laneKey = null
                    if (submitted.isNotBlank() || submittedCategoryKey != null) {
                        submit(submitted, null)
                    }
                }
                ContentCategory.entries.forEach { entry ->
                    CategoryFilter(
                        label = entry.label,
                        selected = category == entry
                    ) {
                        categoryKey = entry.key
                        laneKey = null
                        submit(submitted.ifBlank { query }, entry)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DiscoveryLane.entries.forEach { discoveryLane ->
                    CategoryFilter(
                        label = discoveryLane.label,
                        selected = lane == discoveryLane
                    ) {
                        laneKey = discoveryLane.key
                        categoryKey = discoveryLane.category.key
                        submit(submitted.ifBlank { query }, discoveryLane.category)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (loading) ThinProgress(Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(4.dp))
        }

        if (suggestions.isNotEmpty() && query.trim() != submitted) {
            items(suggestions.take(7), key = { "sug_$it" }) { suggestion ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { submit(suggestion) }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(SadaIcons.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = suggestion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryDim,
                        modifier = Modifier.weight(1f)
                    )
                    Text("suggestion", style = MaterialTheme.typography.labelSmall, color = Muted)
                }
            }
        }

        val current = outcome
        if (current == null || (current.isEmpty && channelMatches.isEmpty() && !loading)) {
            if (current == null) {
                item {
                    Spacer(Modifier.height(20.dp))
                    if (recentSearches.isNotEmpty()) {
                        SectionHeader(
                            title = "Recent",
                            actionLabel = "Clear",
                            onAction = {
                                scope.launch { app.preferences.clearRecentSearches() }
                            }
                        )
                        Spacer(Modifier.height(6.dp))
                        recentSearches.forEach { term ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { submit(term) }
                                    .padding(horizontal = 20.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(SadaIcons.Clock, contentDescription = null, tint = Muted, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(term, style = MaterialTheme.typography.bodyMedium, color = IvoryDim)
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                    SectionHeader(title = "Try")
                    Spacer(Modifier.height(10.dp))
                    listOf("Surah Ar-Rahman", "Naat", "Durood", "Mufti Menk", "Dua Qunoot").forEach { term ->
                        Text(
                            text = term,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Olive,
                            modifier = Modifier
                                .clickable { submit(term) }
                                .padding(horizontal = 20.dp, vertical = 9.dp)
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    InlineNotice(
                        text = "Search suggestions come from the existing provider. A suggestion is never an approval.",
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            } else {
                item {
                    EmptyState(
                        title = "No playable discovery found",
                        message = "SADA does not fabricate results. Try a different phrase, choose a category, or browse the reviewed collection.",
                        icon = SadaIcons.Search,
                        actionLabel = "Browse the collection",
                        onAction = onExplore
                    )
                }
            }
        }

        if (current != null) {
            if (channelMatches.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(12.dp))
                    SectionHeader(
                        title = "Verified channels",
                        actionLabel = "All channels",
                        onAction = onExplore
                    )
                    Spacer(Modifier.height(4.dp))
                }
                items(channelMatches, key = { "search_channel_${it.channelId}" }) { channel ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onChannel(channel.channelId) }
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChannelArtwork(channel = channel, size = 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Ivory,
                                maxLines = 1
                            )
                            Text(
                                text = channel.categoryType.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = Muted
                            )
                        }
                        if (channel.verified) {
                            Icon(
                                SadaIcons.Verified,
                                contentDescription = "Verified",
                                tint = Olive,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            if (categoryMatches.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categoryMatches.forEach { entry ->
                            CategoryFilter(label = entry.label, selected = category == entry) {
                                submit(submitted.ifBlank { query }, entry)
                            }
                        }
                    }
                }
            }

            if (current.lane != null) {
                item {
                    Text(
                        text = "Discovery lane · ${current.lane.label}" +
                            if (current.failedQueries.isNotEmpty()) {
                                " · ${current.failedQueries.size} query lane(s) unavailable"
                            } else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
            }
            if (current.offlineOnly) {
                item {
                    InlineNotice(
                        text = "You are offline. Showing matches from the on-device registry only.",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        accent = true
                    )
                }
            }

            if (current.local.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(16.dp))
                    SectionHeader(title = "In the registry")
                    Spacer(Modifier.height(4.dp))
                }
                items(current.local, key = { "local_${it.id}" }) { track ->
                    val record = app.registryRepository.record(track.id)
                    TrackRow(
                        track = track,
                        category = record?.category,
                        isFavorite = track.id in favoriteIds,
                        isCurrent = playback.currentTrack?.id == track.id,
                        offlineGranted = app.gateway.offlineGranted(track.id),
                        onPlay = {
                            app.playerManager.playTrack(track, current.approved.ifEmpty { current.local })
                            onOpenPlayer()
                        },
                        onToggleFavorite = { scope.launch { toggleFavorite(app, track, favoriteIds, onMessage) } },
                        onPlayNext = { app.playerManager.playNext(track); onMessage("Playing next") },
                        onAddToQueue = { app.playerManager.addToQueue(track); onMessage("Added to queue") },
                        onOpenCreator = { onCreator(track.artist) },
                        onMessage = onMessage
                    )
                }
            }

            if (current.approved.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(title = "Playable discoveries")
                    Spacer(Modifier.height(4.dp))
                }
                items(current.approved, key = { "live_${it.id}" }) { track ->
                    val record = app.registryRepository.record(track.id)
                    TrackRow(
                        track = track,
                        category = record?.category,
                        isFavorite = track.id in favoriteIds,
                        isCurrent = playback.currentTrack?.id == track.id,
                        offlineGranted = app.gateway.offlineGranted(track.id),
                        onPlay = {
                            app.playerManager.playTrack(track, current.approved)
                            onOpenPlayer()
                        },
                        onToggleFavorite = { scope.launch { toggleFavorite(app, track, favoriteIds, onMessage) } },
                        onPlayNext = { app.playerManager.playNext(track); onMessage("Playing next") },
                        onAddToQueue = { app.playerManager.addToQueue(track); onMessage("Added to queue") },
                        onOpenCreator = { onCreator(track.artist) },
                        onMessage = onMessage
                    )
                }
            }

            if (current.candidates.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(24.dp))
                    Hairline(Modifier.padding(horizontal = 20.dp))
                    Spacer(Modifier.height(18.dp))
                    SectionHeader(title = "Needs review")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "These results are ambiguous, conflicting or description-only. They are excluded from playback and the queue.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                }
                items(current.candidates, key = { "cand_${it.track.id}" }) { candidate ->
                    CandidateRow(
                        track = candidate.track,
                        classification = candidate.classification,
                        onClick = { candidateInfo = candidate }
                    )
                }
            }

            if (current.blockedCount > 0) {
                item {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "${current.blockedCount} discovery result${if (current.blockedCount == 1) " was" else "s were"} withheld because the registry status is not approved.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }

            if (current.hasMore) {
                item {
                    if (loadingMore) ThinProgress(Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                    TextButton(
                        onClick = {
                            if (loadingMore) return@TextButton
                            loadingMore = true
                            scope.launch {
                                val next = app.searchRepository.search(
                                    query = submitted,
                                    category = ContentCategory.fromKey(submittedCategoryKey),
                                    lane = DiscoveryLane.fromKey(laneKey),
                                    cursor = current.cursor
                                )
                                outcome = current.copy(
                                    local = (current.local + next.local).distinctBy { it.id },
                                    approved = (current.approved + next.approved).distinctBy { it.id },
                                    candidates = (current.candidates + next.candidates)
                                        .distinctBy { it.track.id },
                                    blockedCount = current.blockedCount + next.blockedCount,
                                    cursor = next.cursor,
                                    failedQueries = next.failedQueries,
                                    error = next.error
                                )
                                error = next.error
                                loadingMore = false
                            }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text("Load more discoveries", color = Olive)
                    }
                }
            }

            if (error != null) {
                item {
                    Spacer(Modifier.height(18.dp))
                    InlineNotice(
                        text = error ?: "",
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { nonce++ }, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text("Retry", color = Olive)
                    }
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
                TextButton(onClick = onOpenPolicy, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text("Why are some results withheld?", color = Olive, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    if (candidateInfo != null) {
        val candidate = candidateInfo!!
        AlertDialog(
            onDismissRequest = { candidateInfo = null },
            containerColor = com.sada.audio.ui.theme.SurfaceHigh,
            title = { Text("Needs review", style = MaterialTheme.typography.headlineMedium, color = Ivory) },
            text = {
                Column {
                    Text(candidate.track.title, style = MaterialTheme.typography.titleLarge, color = Ivory)
                    Spacer(Modifier.height(2.dp))
                    Text(candidate.track.artist, style = MaterialTheme.typography.bodyMedium, color = IvoryDim)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Metadata decision: ${candidate.classification.decision.name} · ${candidate.classification.category.label} (${candidate.classification.score}/100).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryDim
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = candidate.classification.signals.joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = Muted
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "This result is REVIEW, not ALLOW. It is excluded from playback, downloads and the normal queue.",
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryDim
                    )
                }
            },
            confirmButton = {
                Row {
                    TextButton(
                        onClick = {
                            scope.launch {
                                app.preferences.submitReview(ReviewSubmission.from(candidate))
                                onMessage("Added to the local review queue")
                            }
                            candidateInfo = null
                        }
                    ) { Text("Queue for review", color = Olive) }
                    TextButton(onClick = { candidateInfo = null }) { Text("Close", color = Olive) }
                }
            },
            dismissButton = {
                TextButton(onClick = { candidateInfo = null; onOpenPolicy() }) {
                    Text("Read policy", color = IvoryDim)
                }
            }
        )
    }

    LaunchedEffect(Unit) {
        delay(120)
        runCatching { focusRequester.requestFocus() }
    }
}

private suspend fun toggleFavorite(
    app: SadaApplication,
    track: com.sada.audio.domain.model.Track,
    favoriteIds: Set<String>,
    onMessage: (String) -> Unit
) {
    app.musicRepository.toggleFavorite(track)
    onMessage(if (track.id in favoriteIds) "Removed from favourites" else "Added to favourites")
}
