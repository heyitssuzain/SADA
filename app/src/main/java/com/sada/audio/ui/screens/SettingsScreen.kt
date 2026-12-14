package com.sada.audio.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sada.audio.BuildConfig
import com.sada.audio.SadaApplication
import com.sada.audio.content.ReviewSubmissionCodec
import com.sada.audio.content.IslamicAudioPreferences
import com.sada.audio.content.VerificationStatus
import com.sada.audio.ui.components.Hairline
import com.sada.audio.ui.components.InlineNotice
import com.sada.audio.ui.components.KeyValueRow
import com.sada.audio.ui.components.SadaHeader
import com.sada.audio.ui.components.SadaIcons
import com.sada.audio.ui.components.SectionHeader
import com.sada.audio.ui.theme.Hairline as HairlineColor
import com.sada.audio.ui.theme.Ink
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import com.sada.audio.ui.theme.Surface
import com.sada.audio.ui.theme.SurfaceHigh
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    onOpenPlayer: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenPreferences: () -> Unit,
    onOpenPolicy: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenAbout: () -> Unit,
    onMessage: (String) -> Unit
) {
    val app = SadaApplication.from(LocalContext.current)
    val context = LocalContext.current
    val autoplay by app.preferences.isAutoplayEnabled.collectAsStateWithLifecycle(true)
    val reducedMotionPreference by app.preferences.isReducedMotion.collectAsStateWithLifecycle(false)
    val quality by app.preferences.downloadQuality.collectAsStateWithLifecycle("high")
    val downloads by app.downloadManager.downloadsFlow.collectAsStateWithLifecycle(emptyList())
    val records by app.registryRepository.records.collectAsStateWithLifecycle(emptyList())
    val reviewSubmissions by app.preferences.reviewSubmissions.collectAsStateWithLifecycle(emptyList())
    val audioPreferences by app.audioPreferencesRepository.flow
        .collectAsStateWithLifecycle(IslamicAudioPreferences())
    val seedError by app.registryRepository.lastSeedError.collectAsStateWithLifecycle(null)
    val scope = rememberCoroutineScope()

    var qualityDialog by remember { mutableStateOf(false) }
    var clearSearchDialog by remember { mutableStateOf(false) }
    var clearHistoryDialog by remember { mutableStateOf(false) }

    val approved = remember(records) { records.count { it.status == VerificationStatus.APPROVED } }
    val offlineCopies = downloads.count { it.status == "COMPLETED" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 34.dp)
    ) {
        item {
            SadaHeader(
                title = "Settings",
                eyebrow = "Local by design",
                subtitle = "No account, no advertising, no analytics. These controls apply to this device."
            )
        }

        item {
            SectionHeader(title = "Listening")
            Spacer(Modifier.height(4.dp))
        }
        item {
            SettingAction(
                title = "My Islamic Audio Preferences",
                subtitle = "Categories, reciters, scholars, verified channels and discovery rules.",
                value = "${audioPreferences.followedChannels.size} followed",
                onClick = onOpenPreferences
            )
        }

        item {
            Spacer(Modifier.height(10.dp))
            Hairline(Modifier.padding(horizontal = 20.dp), color = HairlineColor)
            Spacer(Modifier.height(22.dp))
            SectionHeader(title = "Playback")
            Spacer(Modifier.height(4.dp))
        }
        item {
            SettingToggle(
                title = "Autoplay the next recording",
                subtitle = "When a recording ends, continue with the rest of the queue.",
                checked = autoplay,
                onCheckedChange = { enabled ->
                    scope.launch { app.preferences.setAutoplayEnabled(enabled) }
                }
            )
        }
        item {
            SettingToggle(
                title = "Reduce motion",
                subtitle = "Collapse transitions and crossfades. The system animation setting is also honoured.",
                checked = reducedMotionPreference,
                onCheckedChange = { enabled ->
                    scope.launch { app.preferences.setReducedMotion(enabled) }
                }
            )
        }
        item {
            SettingAction(
                title = "Download quality",
                subtitle = "Only used when a registry grant allows an offline copy.",
                value = when (quality) {
                    "low" -> "Low · 70 kbps"
                    "medium" -> "Medium · 128 kbps"
                    else -> "High · 160 kbps"
                },
                onClick = { qualityDialog = true }
            )
        }
        item {
            SettingAction(
                title = "Sleep timer",
                subtitle = "Stop playback after a set time.",
                value = "Open player",
                onClick = onOpenPlayer
            )
        }

        item {
            Spacer(Modifier.height(10.dp))
            Hairline(Modifier.padding(horizontal = 20.dp), color = HairlineColor)
            Spacer(Modifier.height(22.dp))
            SectionHeader(title = "Content filtering")
            Spacer(Modifier.height(4.dp))
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                KeyValueRow("Registry entries", approved.toString(), accent = true)
                Hairline(color = HairlineColor)
                KeyValueRow("Review queue", reviewSubmissions.size.toString())
                Hairline(color = HairlineColor)
                KeyValueRow(
                    "Catalog",
                    "v${records.maxOfOrNull { it.catalogVersion } ?: 1} · local registry"
                )
                Hairline(color = HairlineColor)
                KeyValueRow("Offline copies", offlineCopies.toString())
            }
        }
        item {
            Spacer(Modifier.height(10.dp))
            SettingAction(
                title = "Check signed catalog updates",
                subtitle = "Only a cryptographically signed, newer manifest can change the registry.",
                value = null,
                onClick = {
                    scope.launch {
                        val result = app.registryUpdater.update()
                        onMessage(result.message)
                    }
                }
            )
        }
        item {
            SettingAction(
                title = "Export review queue",
                subtitle = "Share local candidate requests with the catalog maintainer. Nothing is uploaded by SADA.",
                value = if (reviewSubmissions.isEmpty()) "Empty" else "${reviewSubmissions.size} pending",
                onClick = {
                    val payload = ReviewSubmissionCodec.encode(reviewSubmissions)
                    if (payload.isBlank()) {
                        onMessage("No review requests to export")
                    } else {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_TEXT, payload)
                            putExtra(Intent.EXTRA_SUBJECT, "SADA review submissions")
                        }
                        context.startActivity(Intent.createChooser(send, "Share review queue"))
                    }
                }
            )
        }
        item {
            Spacer(Modifier.height(10.dp))
            SettingAction(
                title = "How filtering works",
                subtitle = "ALLOW, REVIEW and BLOCK, exact identity, and registry overrides.",
                value = null,
                onClick = onOpenPolicy
            )
        }
        item {
            InlineNotice(
                text = if (seedError == null) {
                    "Metadata decides ALLOW, REVIEW or BLOCK. A signed registry entry can still suspend or reject a recording."
                } else {
                    "The local registry could not be read on this device ($seedError). Registry overrides are unavailable until it is restored."
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                accent = seedError == null
            )
        }
        item {
            SettingAction(
                title = "Offline copies",
                subtitle = "A recording needs an explicit offline grant from its review.",
                value = "$offlineCopies saved",
                onClick = onOpenLibrary
            )
        }

        item {
            Spacer(Modifier.height(10.dp))
            Hairline(Modifier.padding(horizontal = 20.dp), color = HairlineColor)
            Spacer(Modifier.height(22.dp))
            SectionHeader(title = "Privacy & data")
            Spacer(Modifier.height(4.dp))
        }
        item {
            InlineNotice(
                text = "SADA has no login, no cloud library and no advertising SDK. Favourites, playlists, history and the registry stay in this app's private storage.",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }
        item {
            SettingAction(
                title = "Clear search history",
                subtitle = "Removes the recent search terms kept on this device.",
                value = null,
                onClick = { clearSearchDialog = true }
            )
        }
        item {
            SettingAction(
                title = "Clear listening history",
                subtitle = "Favourites, playlists and downloads are not affected.",
                value = null,
                onClick = { clearHistoryDialog = true }
            )
        }

        item {
            Spacer(Modifier.height(10.dp))
            Hairline(Modifier.padding(horizontal = 20.dp), color = HairlineColor)
            Spacer(Modifier.height(22.dp))
            SectionHeader(title = "About")
            Spacer(Modifier.height(4.dp))
        }
        item {
            SettingAction(
                title = "Privacy statement",
                subtitle = "What stays on the device and what the provider can see.",
                value = null,
                onClick = onOpenPrivacy
            )
        }
        item {
            SettingAction(
                title = "Content sources & licensing",
                subtitle = "Provider terms, the limits of client-side review, and corrections.",
                value = null,
                onClick = onOpenSources
            )
        }
        item {
            SettingAction(
                title = "About SADA",
                subtitle = "An audio space for the soul.",
                value = "Version ${BuildConfig.VERSION_NAME}",
                onClick = onOpenAbout
            )
        }
        item {
            Spacer(Modifier.height(18.dp))
            Text(
                text = "SADA does not claim that on-device checks are tamper-proof. They exist so the shipped app cannot quietly play unverified recordings.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(10.dp))
        }
    }

    if (qualityDialog) {
        ChoiceDialog(
            title = "Download quality",
            message = "Applied to future offline copies. Streaming uses the provider's own adaptive quality.",
            options = listOf(
                "high" to "High · 160 kbps",
                "medium" to "Medium · 128 kbps",
                "low" to "Low · 70 kbps"
            ),
            selected = quality,
            onDismiss = { qualityDialog = false },
            onSelect = { value ->
                qualityDialog = false
                scope.launch {
                    app.preferences.setDownloadQuality(value)
                    onMessage("Download quality updated")
                }
            }
        )
    }

    if (clearSearchDialog) {
        ConfirmDialog(
            title = "Clear search history?",
            message = "Recent search terms will be removed from this device.",
            confirmLabel = "Clear",
            onDismiss = { clearSearchDialog = false },
            onConfirm = {
                clearSearchDialog = false
                scope.launch {
                    app.preferences.clearRecentSearches()
                    onMessage("Search history cleared")
                }
            }
        )
    }

    if (clearHistoryDialog) {
        ConfirmDialog(
            title = "Clear listening history?",
            message = "The history list will be emptied. Favourites, playlists and downloads stay where they are.",
            confirmLabel = "Clear",
            onDismiss = { clearHistoryDialog = false },
            onConfirm = {
                clearHistoryDialog = false
                scope.launch {
                    app.musicRepository.clearHistory()
                    onMessage("Listening history cleared")
                }
            }
        )
    }
}

@Composable
private fun SettingToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Ivory)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        Spacer(Modifier.width(14.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Ink,
                checkedTrackColor = Olive,
                checkedBorderColor = Olive,
                uncheckedThumbColor = Muted,
                uncheckedTrackColor = SurfaceHigh,
                uncheckedBorderColor = HairlineColor
            )
        )
    }
}

@Composable
private fun SettingAction(
    title: String,
    subtitle: String?,
    value: String?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Ivory)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
        if (value != null) {
            Spacer(Modifier.width(12.dp))
            Text(value, style = MaterialTheme.typography.labelLarge, color = Olive)
        }
        Spacer(Modifier.width(6.dp))
        Icon(
            SadaIcons.ChevronLeft,
            contentDescription = null,
            tint = Muted,
            modifier = Modifier
                .size(14.dp)
                .rotate(180f)
        )
    }
}

@Composable
private fun ChoiceDialog(
    title: String,
    message: String,
    options: List<Pair<String, String>>,
    selected: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceHigh,
        title = { Text(title, style = MaterialTheme.typography.headlineMedium, color = Ivory) },
        text = {
            Column {
                Text(message, style = MaterialTheme.typography.bodyMedium, color = IvoryDim)
                Spacer(Modifier.height(14.dp))
                options.forEach { (value, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 11.dp),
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
                    Hairline(color = HairlineColor)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = Olive) }
        }
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceHigh,
        title = { Text(title, style = MaterialTheme.typography.headlineMedium, color = Ivory) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium, color = IvoryDim) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = IvoryDim) }
        }
    )
}
