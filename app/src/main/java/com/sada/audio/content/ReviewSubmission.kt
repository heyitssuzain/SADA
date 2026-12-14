package com.sada.audio.content

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * A local, exportable request for a human catalog review.
 *
 * It is deliberately not a "submit to server" button: there is no account and no backend.
 * The queue stays on-device and can be shared by the user with whoever maintains the catalog.
 * It never changes registry status itself.
 */
@Serializable
data class ReviewSubmission(
    val provider: String = ProviderIdentity.YOUTUBE.key,
    val recordingId: String,
    val title: String,
    val creator: String,
    val channel: String? = null,
    val description: String? = null,
    val category: String? = null,
    val confidence: String? = null,
    val decision: String? = null,
    val score: Int = 0,
    val signals: List<String> = emptyList(),
    val note: String = "",
    val submittedAtEpochMs: Long = System.currentTimeMillis()
) {
    companion object {
        fun from(candidate: IslamicContentGateway.Candidate): ReviewSubmission = ReviewSubmission(
            provider = candidate.track.provider,
            recordingId = candidate.track.id,
            title = candidate.track.title.trim().take(220),
            creator = candidate.track.artist.trim().take(160),
            channel = candidate.track.channel?.trim()?.take(160),
            description = candidate.track.description?.trim()?.take(500),
            category = candidate.classification.category.key,
            confidence = candidate.classification.confidence.name,
            decision = candidate.classification.decision.name,
            score = candidate.classification.score,
            signals = candidate.classification.signals.take(8)
        )
    }
}

object ReviewSubmissionCodec {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    fun encode(submissions: List<ReviewSubmission>): String =
        if (submissions.isEmpty()) "" else json.encodeToString(submissions)

    fun decode(raw: String?): List<ReviewSubmission> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<ReviewSubmission>>(raw) }
            .getOrDefault(emptyList())
    }
}
