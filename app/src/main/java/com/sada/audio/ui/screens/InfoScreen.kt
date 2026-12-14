package com.sada.audio.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.sada.audio.ui.components.Hairline
import com.sada.audio.ui.components.InlineNotice
import com.sada.audio.ui.components.SadaHeader
import com.sada.audio.ui.theme.Champagne
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive

private data class DocSection(val title: String, val paragraphs: List<String>)

private data class Doc(
    val title: String,
    val eyebrow: String,
    val intro: String,
    val sections: List<DocSection>,
    val related: List<Pair<String, String>>
)

private fun document(kind: String): Doc = when (kind) {
    "privacy" -> Doc(
        title = "Privacy",
        eyebrow = "What stays on this device",
        intro = "SADA is local-first. There is no account, no cloud library, no advertising SDK and no analytics service.",
        sections = listOf(
            DocSection(
                "Stored locally",
                listOf(
                    "Favourites, playlists, listening history, recent searches, download state, playback preferences and the verified registry live in SADA's private app storage.",
                    "Android backup is disabled for this app, so that data is not copied to a cloud backup by default."
                )
            ),
            DocSection(
                "Network requests",
                listOf(
                    "Playback and search contact the audio provider to resolve a recording and fetch metadata or artwork. The provider sees the request and standard technical information such as your IP address and user agent.",
                    "Optional lyrics lookup runs only when you request lyrics for a recording. There is no background sync and no request made merely to profile you."
                )
            ),
            DocSection(
                "Permissions",
                listOf(
                    "Internet and network state are needed for streaming. A foreground media-playback service keeps audio alive when the screen is off. Notifications are requested for playback controls.",
                    "SADA does not request contacts, location, storage-wide access or microphone access."
                )
            ),
            DocSection(
                "No account, no ads",
                listOf(
                    "Nothing in SADA asks for an email address, phone number or social login. There is no remote profile to delete because none is created."
                )
            ),
            DocSection(
                "Your controls",
                listOf(
                    "Settings can clear search history and listening history. Favourites, playlists and offline rows can be removed from Library. Uninstalling the app removes all local data."
                )
            )
        ),
        related = listOf(
            "sources" to "Content sources & licensing",
            "policy" to "Content filter"
        )
    )

    "sources" -> Doc(
        title = "Sources & licensing",
        eyebrow = "Honest limits",
        intro = "SADA is a discovery client, not the owner or licensor of the recordings it indexes.",
        sections = listOf(
            DocSection(
                "The provider",
                listOf(
                    "Discovery, stream resolution and artwork use the existing provider integration inherited from the playback foundation. SADA does not host audio files and does not claim rights in any recording.",
                    "Listeners are responsible for complying with the provider's terms and with the rights of reciters, publishers and rights-holders."
                )
            ),
            DocSection(
                "Offline copies",
                listOf(
                    "Offline saving is implemented, but it is granted per recording. The bundled registry currently grants no offline copies because the provider's terms do not clearly permit them.",
                    "When a review does not grant an offline copy, SADA streams the recording and explains why the save action is unavailable. It does not silently substitute a different file."
                )
            ),
            DocSection(
                "Corrections and removal",
                listOf(
                    "A review can move a recording to REJECTED or SUSPENDED. Playback, queueing and downloads consult the current status, so a suspended recording stops being resolvable.",
                    "To request a correction or removal, contact the maintainer with the recording identity (provider and video id). Including the exact URL makes the review unambiguous."
                )
            ),
            DocSection(
                "Registry updates",
                listOf(
                    "The bundled registry is available on a fresh install as an override layer. A signed manifest can add, suspend or reject entries; RSA/SHA-256 verification is performed over the exact bytes, and unsigned or tampered manifests are rejected.",
                    "A catalog channel is optional. If no URL/key is configured, the app performs no catalog network request and relies on metadata filtering plus the bundled registry overrides."
                )
            )
        ),
        related = listOf(
            "policy" to "Content filter",
            "privacy" to "Privacy statement"
        )
    )

    "about" -> Doc(
        title = "About SADA",
        eyebrow = "An audio space for the soul",
        intro = "SADA is a quiet, local-first listening space for dynamically discovered Islamic audio: naat, nasheed, manqabat, hamd, Qur'an, durood and salam, lectures and duas.",
        sections = listOf(
            DocSection(
                "Why filtering",
                listOf(
                    "Islamic audio is easy to mislabel. A mainstream song can mention Quran or Naat in its description, and an Islamic channel can publish unrelated material.",
                    "SADA therefore combines a strict metadata filter with an optional registry override. Strong title-level Islamic metadata can become playable immediately; ambiguous results stay out of the queue."
                )
            ),
            DocSection(
                "The experience",
                listOf(
                    "Five destinations - Home, Explore, Search, Library and Settings - share one dark editorial surface. The mini player follows you, and Now Playing holds the large artwork, queue, speed, sleep timer and offline status.",
                    "Arabic and Urdu metadata is rendered with the platform's shaping rather than transliterated away. Reduced Motion collapses transitions instead of merely shortening them."
                )
            ),
            DocSection(
                "The foundation",
                listOf(
                    "Playback, background media session, notification controls, queue handling, download plumbing, artwork and the native stream resolver are reused from the proven foundation rather than reimplemented.",
                    "SADA adds the metadata gate, the registry override layer, the dynamic discovery Home feed and an entirely new interface."
                )
            )
        ),
        related = listOf(
            "policy" to "Content filter",
            "privacy" to "Privacy statement",
            "sources" to "Sources & licensing"
        )
    )

    else -> Doc(
        title = "Content filter",
        eyebrow = "How a discovery becomes playable",
        intro = "SADA uses metadata evidence, then applies an optional registry override. A title, channel or keyword can suggest a category; it cannot guarantee religious suitability.",
        sections = listOf(
            DocSection(
                "ALLOW, REVIEW and BLOCK",
                listOf(
                    "ALLOW: a strong title-level Islamic category match (for example Naat, Nasheed, Quran recitation, Bayan, Taqreer, Dua or Durood) with no strong unrelated-content signal. Playable immediately.",
                    "REVIEW: weak, description-only, channel-only or conflicting metadata. Shown separately and never queued or played.",
                    "BLOCK: clearly unrelated mainstream music, film, anime, sports, remix or similar content. Never playable."
                )
            ),
            DocSection(
                "Evidence inspected",
                listOf(
                    "Title, description, tags when available, provider category text and creator/channel identity are normalized for English, Arabic, Urdu, Hindi and Roman Urdu.",
                    "Accent marks, Arabic letter variants, case and whitespace are normalized. Latin terms use word boundaries so a short string does not match inside an unrelated word.",
                    "Generic words such as music, song, audio or video do not reject content by themselves. A description-only Islamic mention is never enough for ALLOW."
                )
            ),
            DocSection(
                "Registry overrides",
                listOf(
                    "A signed registry entry can still APPROVE, suspend or reject an exact provider video id. Registry suspension and rejection override metadata.",
                    "Downloads are stricter than streaming: only a registry entry with an explicit per-recording offline grant can be saved."
                )
            ),
            DocSection(
                "Streams and identity",
                listOf(
                    "Playback passes the exact provider video id to the existing native resolver. When a stream expires, the same recording is re-resolved; it is never silently replaced.",
                    "Queue insertion, retries, recovery and downloads re-check the current decision."
                )
            ),
            DocSection(
                "The honest caveat",
                listOf(
                    "This is best-effort metadata filtering, not a fatwa, a scholarly endorsement or a guarantee of rights. Client-side checks are not tamper-proof DRM.",
                    "A modified client could bypass them. In an unmodified install, no code path resolves REVIEW or BLOCK content."
                )
            )
        ),
        related = listOf(
            "sources" to "Content sources & licensing",
            "privacy" to "Privacy statement"
        )
    )
}

@Composable
fun InfoScreen(
    kind: String,
    onBack: () -> Unit,
    onOpenInfo: (String) -> Unit
) {
    val doc = document(kind)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 34.dp)
    ) {
        item {
            SadaHeader(
                title = doc.title,
                eyebrow = doc.eyebrow,
                onBack = onBack
            )
        }

        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = doc.intro,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Ivory
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Ø¢ÙˆØ§Ø²Ù Ø³Ú©ÙˆÙ†",
                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                    color = Olive
                )
                Spacer(Modifier.height(18.dp))
                Hairline()
            }
        }

        doc.sections.forEach { section ->
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(22.dp))
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Ivory
                    )
                    Spacer(Modifier.height(8.dp))
                    section.paragraphs.forEach { paragraph ->
                        Text(
                            text = paragraph,
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryDim
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    Hairline()
                }
            }
        }

        if (kind == "policy") {
            item {
                InlineNotice(
                    text = "SADA does not claim these client-side checks are tamper-proof. They exist so the shipped app cannot quietly play or save unverified content.",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                    accent = true
                )
            }
        }

        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Read next",
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted
                )
                Spacer(Modifier.height(6.dp))
                doc.related.forEach { (target, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenInfo(target) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            color = Champagne,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "â†’",
                            style = MaterialTheme.typography.titleMedium,
                            color = Olive
                        )
                    }
                    Hairline()
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "SADA Â· Version 1.0.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted
                )
            }
        }
    }
}
