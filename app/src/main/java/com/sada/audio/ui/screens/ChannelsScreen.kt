package com.sada.audio.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sada.audio.SadaApplication
import com.sada.audio.content.ChannelDirectory
import com.sada.audio.content.IslamicAudioPreferences
import com.sada.audio.content.IslamicChannel
import com.sada.audio.ui.components.ChannelArtwork
import com.sada.audio.ui.components.ClayCard
import com.sada.audio.ui.components.ClayPill
import com.sada.audio.ui.components.EmptyState
import com.sada.audio.ui.components.Hairline
import com.sada.audio.ui.components.SadaHeader
import com.sada.audio.ui.components.SadaIcons
import com.sada.audio.ui.components.VerifiedMark
import com.sada.audio.ui.components.claySurface
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import com.sada.audio.ui.theme.Sunflower
import com.sada.audio.ui.theme.SunflowerSoft
import com.sada.audio.ui.theme.Surface
import kotlinx.coroutines.launch

@Composable
fun ChannelsScreen(
    onOpenChannel: (String) -> Unit,
    onPreferences: () -> Unit,
    onExplore: () -> Unit,
    onMessage: (String) -> Unit
) {
    val app = SadaApplication.from(LocalContext.current)
    val scope = rememberCoroutineScope()
    val catalog by app.channelCatalogRepository.catalog.collectAsStateWithLifecycle()
    val loaded by app.channelCatalogRepository.loaded.collectAsStateWithLifecycle(false)
    val prefs by app.audioPreferencesRepository.flow
        .collectAsStateWithLifecycle(IslamicAudioPreferences())

    var query by rememberSaveable { mutableStateOf("") }
    var directoryKey by rememberSaveable { mutableStateOf(ChannelDirectory.ALL.name) }
    var language by rememberSaveable { mutableStateOf<String?>(null) }
    var onlyFollowed by rememberSaveable { mutableStateOf(false) }

    val directory = ChannelDirectory.entries.firstOrNull { it.name == directoryKey }
        ?: ChannelDirectory.ALL

    LaunchedEffect(Unit) { app.channelCatalogRepository.load() }

    val followedIds = prefs.followedChannels
    val channels = remember(catalog, query, directory, language, onlyFollowed, followedIds,
        prefs.blockedChannels, prefs.disabledChannels) {
        app.channelCatalogRepository
            .search(
                query = query,
                directory = directory,
                language = language,
                followedIds = followedIds
            )
            .filter { !onlyFollowed || it.channelId in followedIds }
            .filter { !prefs.isBlocked(it.channelId) && !prefs.isDisabled(it.channelId) }
    }
    val languages = remember(catalog) { app.channelCatalogRepository.languages() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(bottom = 30.dp)
    ) {
        item {
            SadaHeader(
                title = "Channels",
                eyebrow = "Verified directory",
                subtitle = "${catalog.channels.size} official channels · reciters, scholars, Qur'an and media"
            )
            TextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                placeholder = { Text("Search a channel or reciter", color = Muted) },
                leadingIcon = {
                    Icon(
                        SadaIcons.Search,
                        contentDescription = null,
                        tint = Muted,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                SadaIcons.Close,
                                contentDescription = "Clear",
                                tint = Muted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                textStyle = MaterialTheme.typography.bodyLarge,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {}),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Surface,
                    unfocusedContainerColor = Surface,
                    disabledContainerColor = Surface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = Olive,
                    focusedTextColor = Ivory,
                    unfocusedTextColor = Ivory
                )
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChannelDirectory.entries.forEach { entry ->
                    ClayPill(
                        label = entry.label,
                        selected = directory == entry,
                        onClick = {
                            directoryKey = entry.name
                            onlyFollowed = false
                        }
                    )
                }
                ClayPill(
                    label = "Following",
                    selected = onlyFollowed,
                    onClick = { onlyFollowed = !onlyFollowed },
                    icon = SadaIcons.Heart
                )
            }
            if (languages.size > 1) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClayPill(
                        label = "All languages",
                        selected = language == null,
                        onClick = { language = null }
                    )
                    languages.forEach { code ->
                        ClayPill(
                            label = languageLabel(code),
                            selected = language == code,
                            onClick = { language = if (language == code) null else code }
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Hairline(Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${channels.size} channel${if (channels.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Muted,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Explore",
                    style = MaterialTheme.typography.labelLarge,
                    color = Olive,
                    modifier = Modifier
                        .clickable(onClick = onExplore)
                        .padding(vertical = 4.dp)
                )
                Spacer(Modifier.width(16.dp))
                Text(
                    text = "Preferences",
                    style = MaterialTheme.typography.labelLarge,
                    color = Olive,
                    modifier = Modifier
                        .clickable(onClick = onPreferences)
                        .padding(vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        if (!loaded) {
            item {
                Text(
                    text = "Opening the verified directory…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
                )
            }
        } else if (channels.isEmpty()) {
            item {
                EmptyState(
                    title = "No channel matches",
                    message = "Try a shorter name, another language, or clear the category filters.",
                    icon = SadaIcons.Search,
                    actionLabel = "Clear filters",
                    onAction = {
                        query = ""
                        directoryKey = ChannelDirectory.ALL.name
                        language = null
                        onlyFollowed = false
                    }
                )
            }
        } else {
            items(channels, key = { it.channelId }) { channel ->
                ChannelRow(
                    channel = channel,
                    followed = channel.channelId in followedIds,
                    onOpen = { onOpenChannel(channel.channelId) },
                    onFollow = {
                        val follow = channel.channelId !in followedIds
                        scope.launch {
                            app.audioPreferencesRepository.follow(channel, follow)
                            onMessage(if (follow) "Following ${channel.name}" else "Removed ${channel.name}")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ChannelRow(
    channel: IslamicChannel,
    followed: Boolean,
    onOpen: () -> Unit,
    onFollow: () -> Unit
) {
    ClayCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        onClick = onOpen,
        shape = RoundedCornerShape(24.dp),
        background = Surface,
        contentPadding = PaddingValues(13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChannelArtwork(channel = channel, size = 58.dp)
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = Ivory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (channel.verified) {
                        Spacer(Modifier.width(5.dp))
                        Icon(
                            SadaIcons.Verified,
                            contentDescription = "Verified",
                            tint = Olive,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${channel.categoryType.label} · ${languageLabel(channel.language)}" +
                        if (channel.country.isNotBlank()) " · ${channel.country}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .claySurface(
                        shape = CircleShape,
                        background = if (followed) Sunflower else SunflowerSoft,
                        elevation = 3.dp
                    )
                    .clickable(onClick = onFollow)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (followed) "Following" else "Follow",
                    style = MaterialTheme.typography.labelSmall,
                    color = Ivory
                )
            }
        }
    }
}

internal fun languageLabel(code: String): String = when (code.lowercase()) {
    "ur" -> "Urdu"
    "ar" -> "Arabic"
    "en" -> "English"
    "hi" -> "Hindi"
    "bn" -> "Bengali"
    "pa" -> "Punjabi"
    "ps" -> "Pashto"
    "sd" -> "Sindhi"
    "tr" -> "Turkish"
    "id" -> "Indonesian"
    "ms" -> "Malay"
    "fa" -> "Persian"
    "fr" -> "French"
    "de" -> "German"
    "es" -> "Spanish"
    "ru" -> "Russian"
    else -> code.uppercase()
}
