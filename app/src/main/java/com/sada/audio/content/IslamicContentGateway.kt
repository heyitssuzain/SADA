package com.sada.audio.content

import com.sada.audio.domain.model.Track

/**
 * The mandatory gate between discovery and the existing playback/download pipeline.
 *
 * Playback is allowed only when the exact recording identity exists in the verified registry,
 * the provider matches, and the status is APPROVED. Titles, descriptions and keyword matches
 * are never consulted here.
 */
class IslamicContentGateway(
    private val registry: VerifiedRegistryView
) {

    sealed interface Authorization {
        data object Allowed : Authorization
        data class Denied(val reason: DenialReason, val message: String) : Authorization
    }

    enum class DenialReason {
        NOT_REGISTERED,
        PROVIDER_MISMATCH,
        PENDING,
        REJECTED,
        SUSPENDED,
        OFFLINE_NOT_PERMITTED
    }

    data class Candidate(
        val track: Track,
        val classification: ContentClassifier.Result
    )

    data class SearchEvaluation(
        val approved: List<Track>,
        val candidates: List<Candidate>,
        val blocked: List<Track>
    )

    fun authorizePlayback(track: Track): Authorization = authorize(track, forDownload = false)

    fun authorizePlayback(recordingId: String, provider: String = ProviderIdentity.YOUTUBE.key): Authorization =
        authorize(recordingId, provider, forDownload = false)

    fun authorizeDownload(track: Track): Authorization = authorize(track, forDownload = true)

    private fun authorize(track: Track, forDownload: Boolean): Authorization =
        authorize(track.id, track.provider, forDownload)

    private fun authorize(recordingId: String, provider: String, forDownload: Boolean): Authorization {
        val record = registry.record(recordingId)
            ?: return Authorization.Denied(
                DenialReason.NOT_REGISTERED,
                "This recording is not in SADA's verified registry."
            )
        if (!record.provider.key.equals(provider, ignoreCase = true)) {
            return Authorization.Denied(
                DenialReason.PROVIDER_MISMATCH,
                "The recording's provider does not match its verified identity."
            )
        }
        when (record.status) {
            VerificationStatus.APPROVED -> Unit
            VerificationStatus.PENDING -> return Authorization.Denied(
                DenialReason.PENDING,
                "This recording is awaiting editorial review."
            )
            VerificationStatus.REJECTED -> return Authorization.Denied(
                DenialReason.REJECTED,
                "This recording was rejected during review."
            )
            VerificationStatus.SUSPENDED -> return Authorization.Denied(
                DenialReason.SUSPENDED,
                "This recording has been suspended from SADA."
            )
        }
        if (forDownload && record.offlinePermission != OfflinePermission.GRANTED) {
            return Authorization.Denied(
                DenialReason.OFFLINE_NOT_PERMITTED,
                "The review does not grant offline copies for this recording."
            )
        }
        return Authorization.Allowed
    }

    fun categoryOf(recordingId: String): ContentCategory? = registry.record(recordingId)?.category

    fun statusOf(recordingId: String): VerificationStatus? = registry.record(recordingId)?.status

    fun offlineGranted(recordingId: String): Boolean =
        registry.record(recordingId)?.offlinePermission == OfflinePermission.GRANTED

    fun isApproved(recordingId: String): Boolean =
        registry.record(recordingId)?.status == VerificationStatus.APPROVED

    /**
     * Partitions live discovery results.
     *
     *  - registered + APPROVED  -> approved (canonical metadata)
     *  - registered + other     -> blocked (never shown as playable)
     *  - unregistered           -> advisory candidate only, and only if classification finds
     *                              a plausible Islamic category
     *  - everything else        -> dropped
     */
    fun evaluate(
        tracks: List<Track>,
        categoryHint: ContentCategory? = null
    ): SearchEvaluation {
        val approved = mutableListOf<Track>()
        val candidates = mutableListOf<Candidate>()
        val blocked = mutableListOf<Track>()
        val seen = mutableSetOf<String>()

        for (track in tracks) {
            if (!seen.add(track.id)) continue
            val record = registry.record(track.id)
            if (record != null) {
                if (record.status == VerificationStatus.APPROVED) {
                    approved += canonical(track, record)
                } else {
                    blocked += track
                }
                continue
            }
            val classification = ContentClassifier.classify(
                title = track.title,
                creator = track.artist,
                description = track.description.orEmpty(),
                channel = track.channel.orEmpty(),
                categoryHint = categoryHint,
                providerId = track.id
            ) ?: continue
            candidates += Candidate(track = track, classification = classification)
        }
        return SearchEvaluation(approved, candidates, blocked)
    }

    private fun canonical(track: Track, record: VerifiedRecording): Track = track.copy(
        title = record.title,
        artist = record.creator,
        durationSeconds = if (record.durationSeconds > 0) record.durationSeconds else track.durationSeconds,
        provider = record.provider.key,
        channel = record.channel ?: track.channel,
        language = record.language
    )
}
