package com.sada.audio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sada.audio.SadaApplication
import com.sada.audio.content.ChannelCategory
import com.sada.audio.content.DiscoveryLane
import com.sada.audio.content.IslamicAudioPreferences
import com.sada.audio.content.IslamicChannel
import com.sada.audio.ui.components.ChannelArtwork
import com.sada.audio.ui.components.ClayCard
import com.sada.audio.ui.components.ClayPill
import com.sada.audio.ui.components.Hairline
import com.sada.audio.ui.components.SadaButton
import com.sada.audio.ui.components.SadaHeader
import com.sada.audio.ui.components.SadaIcons
import com.sada.audio.ui.components.claySurface
import com.sada.audio.ui.theme.Hairline as HairlineColor
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import com.sada.audio.ui.theme.Sunflower
import com.sada.audio.ui.theme.SunflowerSoft
import com.sada.audio.ui.theme.Surface
import kotlinx.coroutines.launch

/**
 * “My Islamic Audio Preferences” — the one place that shapes every shelf, search result and
 * channel page. Category toggles map to the twelve discovery lanes; follow/mute/block state is
 * stored by stable channel id so a directory update never breaks a preference.
 */
@Composable
fun AudioPreferencesScreen(
    onBack: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val app = SadaApplication.from(LocalContext.current)
    val scope = rememberCoroutineScope()
    val prefs by app.audioPreferencesRepository.flow
        .collectAsStateWithLifecycle(IslamicAudioPreferences())
    val catalog by app.channelCatalogRepository.catalog.collectAsStateWithLifecycle()
    var reciterQuery by rememberSaveable { mutableStateOf("") }
    var channelQuery by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) { app.channelCatalogRepository.load() }

    val reciterResults = remember(catalog, reciterQuery, prefs) {
        app.channelCatalogRepository
            .search(reciterQuery, followedIds = prefs.followedChannels)
            .filter {
                it.categoryType == ChannelCategory.RECITER ||
                    it.categoryType == ChannelCategory.NASHEED ||
                    it.categoryType == ChannelCategory.SCHOLAR
            }
            .take(10)
    }
    val channelResults = remember(catalog, channelQuery, prefs) {
        app.channelCatalogRepository
            .search(channelQuery, followedIds = prefs.followedChannels)
            .take(12)
    }
    val followed = remember(catalog, prefs) {
        catalog.channels.filter { prefs.isFollowed(it.channelId, it.name) }
    }
    val muted = remember(catalog, prefs) {
        catalog.channels.filter { prefs.isDisabled(it.channelId) }
    }
    val blocked = remember(catalog, prefs) {
        catalog.channels.filter { prefs.isBlocked(it.channelId) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(bottom = 40.dp)
    ) {
        item {
            SadaHeader(
                title = "My Islamic Audio",
                eyebrow = "Personal preferences",
                subtitle = "Choose the sound families and channels you want to hear. Followed content comes first.",
                onBack = onBack
            )
        }

        // Categories
        item {
            PrefTitle("Categories")
            Text(
                text = "Turn a sound family off to remove it from Home, search and channel pages.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(8.dp))
            DiscoveryLane.entries.chunked(2).forEach { pair ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { lane ->
                        CategoryToggle(
                            label = lane.label,
                            enabled = prefs.isCategoryEnabled(lane.key),
                            modifier = Modifier.weight(1f)
                        ) {
                            scope.launch {
                                app.audioPreferencesRepository.setCategoryEnabled(
                                    lane.key,
                                    !prefs.isCategoryEnabled(lane.key)
                                )
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Reset all preferences",
                style = MaterialTheme.typography.labelLarge,
                color = Olive,
                modifier = Modifier
                    .clickable {
                        scope.launch {
                            app.audioPreferencesRepository.reset()
                            onMessage("Audio preferences reset")
                        }
                    }
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }

        // Reciters and scholars
        item {
            Spacer(Modifier.height(18.dp))
            Hairline(Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(18.dp))
            PrefTitle("Reciters & scholars")
            Text(
                text = "Follow a reciter or scholar by their official directory name.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(8.dp))
            SearchField(
                value = reciterQuery,
                placeholder = "Search reciters and scholars",
                onChange = { reciterQuery = it }
            )
            Spacer(Modifier.height(8.dp))
            if (reciterResults.isEmpty()) {
                Text(
                    text = "No matching reciter or scholar in the verified directory.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            } else {
                reciterResults.forEach { channel ->
                    PreferenceChannelRow(
                        channel = channel,
                        prefs = prefs,
                        showChannelActions = false,
                        onOpen = { onOpenChannel(channel.channelId) },
                        onFollow = {
                            val follow = !prefs.isFollowed(channel.channelId, channel.name)
                            scope.launch {
                                app.audioPreferencesRepository.follow(channel, follow)
                                onMessage(if (follow) "Following ${channel.name}" else "Removed ${channel.name}")
                            }
                        }
                    )
                }
            }
        }

        // Followed summary
        if (followed.isNotEmpty()) {
            item {
                Spacer(Modifier.height(16.dp))
                PrefTitle("Following")
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    followed.take(12).forEach { channel ->
                        ClayPill(
                            label = channel.name.take(18),
                            selected = true,
                            onClick = { onOpenChannel(channel.channelId) }
                        )
                    }
                }
                Text(
                    text = "${followed.size} channel${if (followed.size == 1) "" else "s"} followed",
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
        }

        // Channel directory
        item {
            Spacer(Modifier.height(10.dp))
            Hairline(Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(18.dp))
            PrefTitle("Channel directory")
            Text(
                text = "Follow, mute or block a verified channel. Muted and blocked channels are excluded everywhere.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(8.dp))
            SearchField(
                value = channelQuery,
                placeholder = "Search the verified directory",
                onChange = { channelQuery = it }
            )
            Spacer(Modifier.height(8.dp))
        }
        items(channelResults, key = { "pref_${it.channelId}" }) { channel ->
            PreferenceChannelRow(
                channel = channel,
                prefs = prefs,
                showChannelActions = true,
                onOpen = { onOpenChannel(channel.channelId) },
                onFollow = {
                    val follow = !prefs.isFollowed(channel.channelId, channel.name)
                    scope.launch {
                        app.audioPreferencesRepository.follow(channel, follow)
                        onMessage(if (follow) "Following ${channel.name}" else "Removed ${channel.name}")
                    }
                }
            )
        }

        if (muted.isNotEmpty() || blocked.isNotEmpty()) {
            item {
                Spacer(Modifier.height(12.dp))
                PrefTitle("Hidden channels")
                Spacer(Modifier.height(6.dp))
                muted.forEach { channel ->
                    HiddenChannelRow(
                        channel = channel,
                        label = "Muted",
                        onRestore = {
                            scope.launch {
                                app.audioPreferencesRepository.setChannelDisabled(channel.channelId, false)
                            }
                        }
                    )
                }
                blocked.forEach { channel ->
                    HiddenChannelRow(
                        channel = channel,
                        label = "Blocked",
                        onRestore = {
                            scope.launch {
                                app.audioPreferencesRepository.setChannelBlocked(channel.channelId, false)
                            }
                        }
                    )
                }
            }
        }

        // Discovery filters
        item {
            Spacer(Modifier.height(18.dp))
            Hairline(Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(18.dp))
            PrefTitle("Discovery filters")
            Spacer(Modifier.height(6.dp))
            PrefToggle(
                title = "Only followed channels",
                subtitle = "Hide every recording that is not from a followed channel or person.",
                checked = prefs.onlyFollowed,
                onChange = {
                    scope.launch {
                        app.audioPreferencesRepository.setOnlyFollowed(it)
                    }
                }
            )
            PrefToggle(
                title = "Include other verified channels",
                subtitle = "Allow verified channels you have not followed.",
                checked = prefs.includeOtherVerified,
                onChange = {
                    scope.launch {
                        app.audioPreferencesRepository.setIncludeOtherVerified(it)
                    }
                }
            )
            PrefToggle(
                title = "Include new discoveries",
                subtitle = "Allow clear metadata-approved recordings from unlisted channels.",
                checked = prefs.includeNewDiscoveries,
                onChange = {
                    scope.launch {
                        app.audioPreferencesRepository.setIncludeNewDiscoveries(it)
                    }
                }
            )
            PrefToggle(
                title = "Hide unverified channels",
                subtitle = "Only recordings from exact, verified directory channels appear.",
                checked = prefs.hideUnverified,
                onChange = {
                    scope.launch {
                        app.audioPreferencesRepository.setHideUnverified(it)
                    }
                }
            )
        }

        item {
            Spacer(Modifier.height(18.dp))
            Text(
                text = "These rules are applied on-device. The provider still supplies search results and streams; SADA does not bypass any platform restriction.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }
}

@Composable
private fun PrefTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        color = Ivory,
        modifier = Modifier.padding(horizontal = 20.dp)
    )
}

@Composable
private fun CategoryToggle(
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .claySurface(
                shape = RoundedCornerShape(50),
                background = if (enabled) Sunflower else Surface,
                elevation = if (enabled) 3.dp else 5.dp
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (enabled) SadaIcons.Check else SadaIcons.Plus,
            contentDescription = null,
            tint = if (enabled) Ivory else Muted,
            modifier = Modifier.size(13.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Ivory,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SearchField(value: String, placeholder: String, onChange: (String) -> Unit) {
    TextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        placeholder = { Text(placeholder, color = Muted) },
        leadingIcon = {
            Icon(
                SadaIcons.Search,
                contentDescription = null,
                tint = Muted,
                modifier = Modifier.size(18.dp)
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(50),
        textStyle = MaterialTheme.typography.bodyMedium,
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
}

@Composable
private fun PreferenceChannelRow(
    channel: IslamicChannel,
    prefs: IslamicAudioPreferences,
    showChannelActions: Boolean,
    onOpen: () -> Unit,
    onFollow: () -> Unit
) {
    val app = SadaApplication.from(LocalContext.current)
    val scope = rememberCoroutineScope()
    val followed = prefs.isFollowed(channel.channelId, channel.name)
    val muted = prefs.isDisabled(channel.channelId)
    val blocked = prefs.isBlocked(channel.channelId)

    ClayCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChannelArtwork(
                channel = channel,
                size = 46.dp,
                modifier = Modifier.clickable(onClick = onOpen)
            )
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (muted || blocked) Muted else Ivory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = channel.categoryType.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .claySurface(
                        shape = CircleShape,
                        background = if (followed) Sunflower else Surface,
                        elevation = 2.dp
                    )
                    .clickable(onClick = onFollow)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (followed) "Following" else "Follow",
                    style = MaterialTheme.typography.labelSmall,
                    color = Ivory
                )
            }
        }
        if (showChannelActions) {
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = if (muted) "Unmute" else "Mute",
                    style = MaterialTheme.typography.labelSmall,
                    color = Olive,
                    modifier = Modifier
                        .clickable {
                            scope.launch {
                                app.audioPreferencesRepository.setChannelDisabled(channel.channelId, !muted)
                            }
                        }
                        .padding(vertical = 4.dp)
                )
                Text(
                    text = if (blocked) "Unblock" else "Block",
                    style = MaterialTheme.typography.labelSmall,
                    color = Olive,
                    modifier = Modifier
                        .clickable {
                            scope.launch {
                                app.audioPreferencesRepository.setChannelBlocked(channel.channelId, !blocked)
                            }
                        }
                        .padding(vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun HiddenChannelRow(channel: IslamicChannel, label: String, onRestore: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = channel.name,
            style = MaterialTheme.typography.bodyMedium,
            color = IvoryDim,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "$label · Restore",
            style = MaterialTheme.typography.labelSmall,
            color = Olive,
            modifier = Modifier
                .clickable(onClick = onRestore)
                .padding(6.dp)
        )
    }
}

@Composable
private fun PrefToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Ivory)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Ivory,
                checkedTrackColor = Sunflower,
                checkedBorderColor = Sunflower,
                uncheckedThumbColor = Muted,
                uncheckedTrackColor = SunflowerSoft,
                uncheckedBorderColor = HairlineColor
            )
        )
    }
}
