package com.sada.audio.content

import com.sada.audio.domain.model.Track

internal class FakeRegistry(records: List<VerifiedRecording>) : VerifiedRegistryView {
    private val byId = records.associateBy { it.recordingId }

    override fun record(id: String): VerifiedRecording? = byId[id]
}

internal fun recording(
    id: String,
    status: VerificationStatus = VerificationStatus.APPROVED,
    category: ContentCategory = ContentCategory.NAAT,
    provider: ProviderIdentity = ProviderIdentity.YOUTUBE,
    offline: OfflinePermission = OfflinePermission.NOT_PERMITTED,
    title: String = "Reviewed title",
    creator: String = "Reviewed creator",
    titleArabic: String? = null
): VerifiedRecording = VerifiedRecording(
    recordingId = id,
    provider = provider,
    title = title,
    titleArabic = titleArabic,
    creator = creator,
    category = category,
    language = "ur",
    durationSeconds = 300L,
    channel = "Reviewed channel",
    status = status,
    offlinePermission = offline,
    reviewNote = "Exact recording identity checked by a reviewer.",
    reviewedAtEpochMs = 1_735_689_600_000L,
    policyVersion = 1,
    catalogVersion = 1
)

internal fun track(
    id: String,
    title: String = "Discovered title",
    artist: String = "Discovered artist",
    provider: String = "YOUTUBE"
): Track = Track(
    id = id,
    title = title,
    artist = artist,
    provider = provider
)
