package com.sada.audio.content

import com.sada.audio.domain.model.Track

/**
 * The mandatory gate between discovery and the existing playback/download pipeline.
 *
 * Approval is no longer required for every recording. An unregistered recording may play when
 * the metadata classifier returns [ContentClassifier.Decision.ALLOW]. Explicit registry
 * rejections and suspensions still override metadata, so a maintainer can always remove a
 * recording. REVIEW and BLOCK never enter the playback queue.
 *
 * Downloads are stricter: only a registry entry with a per-recording offline grant can be
 * saved. This keeps provider/rights-holder restrictions independent of the discovery filter.
 */
class IslamicContentGateway(
    private val registry: VerifiedRegistryView
) {

    /**
     * Channel ids verified by exact id + official handle in the bundled directory. Trust is
     * deliberately scoped to these ids: an upload from a verified channel may play without a
     * keyword match, while an explicit registry rejection/suspension still wins. Unverified
     * channels continue to go through the metadata classifier.
     */
    @Volatile
    private var verifiedChannelIds: Set<String> = emptySet()

    fun updateVerifiedChannels(channelIds: Set<String>) {
        verifiedChannelIds = channelIds.toSet()
    }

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
        METADATA_BLOCKED,
        METADATA_NEEDS_REVIEW,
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

    /**
     * Identity-only authorisation is still registry-only because no metadata is available.
     * Playback call sites use the full [Track] overload.
     */
    fun authorizePlayback(
        recordingId: String,
        provider: String = ProviderIdentity.YOUTUBE.key
    ): Authorization {
        val record = registry.record(recordingId)
            ?: return Authorization.Denied(
                DenialReason.METADATA_NEEDS_REVIEW,
                "This recording needs metadata before it can be played."
            )
        return authorizeRecord(record, provider, forDownload = false)
    }

    fun authorizeDownload(track: Track): Authorization = authorize(track, forDownload = true)

    private fun authorize(track: Track, forDownload: Boolean): Authorization {
        val record = registry.record(track.id)
        if (record != null) {
            return authorizeRecord(record, track.provider, forDownload)
        }

        if (forDownload) {
            return Authorization.Denied(
                DenialReason.OFFLINE_NOT_PERMITTED,
                "Only a recording with an explicit offline grant can be saved."
            )
        }

        if (!track.channelId.isNullOrBlank() && track.channelId in verifiedChannelIds) {
            return Authorization.Allowed
        }

        val assessment = ContentClassifier.assess(track)
        return when (assessment.decision) {
            ContentClassifier.Decision.ALLOW -> Authorization.Allowed
            ContentClassifier.Decision.BLOCK -> Authorization.Denied(
                DenialReason.METADATA_BLOCKED,
                "This result appears to be unrelated mainstream or non-Islamic audio."
            )
            ContentClassifier.Decision.REVIEW -> Authorization.Denied(
                DenialReason.METADATA_NEEDS_REVIEW,
                "This result has conflicting or insufficient Islamic metadata."
            )
        }
    }

    private fun authorizeRecord(
        record: VerifiedRecording,
        provider: String,
        forDownload: Boolean
    ): Authorization {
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

    fun categoryOf(recordingId: String): ContentCategory? =
        registry.record(recordingId)?.category

    fun categoryOf(track: Track): ContentCategory? =
        registry.record(track.id)?.category
            ?: ContentCategory.fromKey(track.categoryKey)
            ?: ContentClassifier.assess(track).category

    fun statusOf(recordingId: String): VerificationStatus? = registry.record(recordingId)?.status

    fun offlineGranted(recordingId: String): Boolean =
        registry.record(recordingId)?.offlinePermission == OfflinePermission.GRANTED

    /** Registry approval, kept for library labels and legacy compatibility. */
    fun isApproved(recordingId: String): Boolean =
        registry.record(recordingId)?.status == VerificationStatus.APPROVED

    /** True when this exact track can enter playback right now. */
    fun isPlayable(track: Track): Boolean = authorizePlayback(track) is Authorization.Allowed

    /**
     * Partitions live discovery results:
     *  - registered + APPROVED          -> playable (canonical registry metadata)
     *  - registered + PENDING/REJECTED/SUSPENDED -> blocked (registry override)
     *  - unregistered + metadata ALLOW  -> playable
     *  - unregistered + metadata REVIEW -> candidates (never playable)
     *  - unregistered + metadata BLOCK  -> blocked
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

            if (!track.channelId.isNullOrBlank() && track.channelId in verifiedChannelIds) {
                approved += track.copy(categoryKey = track.categoryKey ?: categoryHint?.key)
                continue
            }

            val assessment = ContentClassifier.assess(track, categoryHint)
            when (assessment.decision) {
                ContentClassifier.Decision.ALLOW -> {
                    approved += track.copy(categoryKey = assessment.category?.key)
                }
                ContentClassifier.Decision.REVIEW -> {
                    val category = assessment.category
                    if (category != null) {
                        candidates += Candidate(
                            track = track.copy(categoryKey = category.key),
                            classification = ContentClassifier.Result(
                                category = category,
                                score = assessment.score,
                                confidence = assessment.confidence,
                                signals = assessment.signals,
                                decision = assessment.decision
                            )
                        )
                    } else {
                        blocked += track
                    }
                }
                ContentClassifier.Decision.BLOCK -> blocked += track
            }
        }
        return SearchEvaluation(approved, candidates, blocked)
    }

    private fun canonical(track: Track, record: VerifiedRecording): Track = track.copy(
        title = record.title,
        artist = record.creator,
        durationSeconds = if (record.durationSeconds > 0) record.durationSeconds else track.durationSeconds,
        provider = record.provider.key,
        channel = record.channel ?: track.channel,
        language = record.language,
        categoryKey = record.category.key
    )
}