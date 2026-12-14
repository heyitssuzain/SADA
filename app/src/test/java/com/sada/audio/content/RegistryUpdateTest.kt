package com.sada.audio.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RegistryUpdateTest {

    @Test
    fun `an older manifest cannot revive a suspended recording`() {
        val suspended = recording(
            id = "recording_01",
            status = VerificationStatus.SUSPENDED
        ).copy(reviewedAtEpochMs = 200L)
        val olderApproval = recording(
            id = "recording_01",
            status = VerificationStatus.APPROVED
        ).copy(reviewedAtEpochMs = 100L)

        val writes = RegistryMerge.toWrite(
            existing = mapOf(suspended.recordingId to suspended),
            incoming = listOf(olderApproval)
        )

        assertTrue(writes.isEmpty())
    }

    @Test
    fun `a newer approval can replace an older review`() {
        val old = recording(id = "recording_02").copy(reviewedAtEpochMs = 100L)
        val new = recording(id = "recording_02").copy(reviewedAtEpochMs = 300L)

        val writes = RegistryMerge.toWrite(
            existing = mapOf(old.recordingId to old),
            incoming = listOf(new)
        )

        assertEquals(1, writes.size)
        assertEquals(300L, writes.single().reviewedAtEpochMs)
    }

    @Test
    fun `stale catalog versions are rejected`() {
        val stale = RegistryUpdatePolicy.evaluate(manifestVersion = 2, installedVersion = 3)
        val equal = RegistryUpdatePolicy.evaluate(manifestVersion = 3, installedVersion = 3)
        val newer = RegistryUpdatePolicy.evaluate(manifestVersion = 4, installedVersion = 3)
        val invalid = RegistryUpdatePolicy.evaluate(manifestVersion = 0, installedVersion = 0)
        val unsupported = RegistryUpdatePolicy.evaluate(
            manifestVersion = 4,
            installedVersion = 3,
            schemaVersion = 2
        )

        assertTrue(stale is RegistryUpdatePolicy.Decision.Reject)
        assertTrue(equal is RegistryUpdatePolicy.Decision.Accept)
        assertTrue(newer is RegistryUpdatePolicy.Decision.Accept)
        assertTrue(invalid is RegistryUpdatePolicy.Decision.Reject)
        assertTrue(unsupported is RegistryUpdatePolicy.Decision.Reject)
    }

    @Test
    fun `review submission export round trips exact identity`() {
        val candidate = IslamicContentGateway.Candidate(
            track = track("exact_id_01", title = "Naat Sharif", artist = "A reciter"),
            classification = ContentClassifier.Result(
                category = ContentCategory.NAAT,
                score = 56,
                confidence = ContentClassifier.Confidence.NEEDS_REVIEW,
                signals = listOf("naat")
            )
        )
        val submission = ReviewSubmission.from(candidate)

        val decoded = ReviewSubmissionCodec.decode(
            ReviewSubmissionCodec.encode(listOf(submission))
        )

        assertEquals(1, decoded.size)
        assertEquals("exact_id_01", decoded.single().recordingId)
        assertEquals("NAAT", decoded.single().category)
        assertEquals("NEEDS_REVIEW", decoded.single().confidence)
    }
}