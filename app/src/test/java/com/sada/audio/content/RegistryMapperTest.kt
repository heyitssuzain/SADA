package com.sada.audio.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RegistryMapperTest {

    private fun asset(vararg entries: RegistryEntryDto): RegistryAssetDto =
        RegistryAssetDto(catalogVersion = 3, policyVersion = 2, entries = entries.toList())

    private fun entry(
        id: String = "naat_000010",
        status: String = "APPROVED",
        category: String = "NAAT",
        note: String = "Exact recording identity checked.",
        reviewedAt: String = "2025-01-02",
        offline: String = "NOT_PERMITTED"
    ): RegistryEntryDto = RegistryEntryDto(
        recordingId = id,
        provider = "YOUTUBE",
        title = "A reviewed naat",
        titleArabic = "نعت",
        creator = "A reviewer-confirmed reciter",
        category = category,
        language = "ur",
        durationSeconds = 420,
        status = status,
        offlinePermission = offline,
        reviewNote = note,
        reviewedAt = reviewedAt
    )

    @Test
    fun `valid approved entry maps with review evidence`() {
        val mapped = RegistryMapper.map(asset(entry()))

        assertEquals(1, mapped.entries.size)
        val record = mapped.entries.single()
        assertEquals(VerificationStatus.APPROVED, record.status)
        assertEquals("نعت", record.titleArabic)
        assertEquals(3, record.catalogVersion)
        assertEquals(2, record.policyVersion)
        assertTrue(record.reviewedAtEpochMs > 0L)
        assertEquals(0, mapped.rejectedCount)
    }

    @Test
    fun `approval without a written note fails closed to pending`() {
        val mapped = RegistryMapper.map(asset(entry(note = "short")))

        assertEquals(VerificationStatus.PENDING, mapped.entries.single().status)
    }

    @Test
    fun `approval without a review date fails closed to pending`() {
        val mapped = RegistryMapper.map(asset(entry(reviewedAt = "")))

        assertEquals(VerificationStatus.PENDING, mapped.entries.single().status)
    }

    @Test
    fun `malformed id is dropped rather than guessed`() {
        val mapped = RegistryMapper.map(asset(entry(id = "!!")))

        assertTrue(mapped.entries.isEmpty())
        assertEquals(1, mapped.rejectedCount)
    }

    @Test
    fun `unknown category and provider are dropped`() {
        val mapped = RegistryMapper.map(
            asset(
                entry(id = "naat_000011", category = "SOMETHING"),
                entry(id = "naat_000012").copy(provider = "VIMEO")
            )
        )

        assertTrue(mapped.entries.isEmpty())
        assertEquals(2, mapped.rejectedCount)
    }

    @Test
    fun `duplicate recording ids are rejected`() {
        val mapped = RegistryMapper.map(asset(entry(), entry()))

        assertEquals(1, mapped.entries.size)
        assertEquals(1, mapped.rejectedCount)
    }

    @Test
    fun `offline permission is per recording and defaults closed`() {
        val mapped = RegistryMapper.map(
            asset(
                entry(id = "naat_000013", offline = "GRANTED"),
                entry(id = "naat_000014", offline = "SOMETHING_ELSE")
            )
        )

        val granted = mapped.entries.first { it.recordingId == "naat_000013" }
        val closed = mapped.entries.first { it.recordingId == "naat_000014" }
        assertEquals(OfflinePermission.GRANTED, granted.offlinePermission)
        assertEquals(OfflinePermission.NOT_PERMITTED, closed.offlinePermission)
    }

    @Test
    fun `dates accept ISO instants and plain calendar dates`() {
        assertTrue(RegistryMapper.parseDate("2025-01-02T03:04:05Z") > 0L)
        assertTrue(RegistryMapper.parseDate("2025-01-02") > 0L)
        assertEquals(0L, RegistryMapper.parseDate(""))
        assertEquals(0L, RegistryMapper.parseDate("not a date"))
    }

    @Test
    fun `status keys are case insensitive and unknown values are dropped`() {
        val mapped = RegistryMapper.map(
            asset(
                entry(id = "naat_000015", status = "suspended"),
                entry(id = "naat_000016", status = "MAYBE")
            )
        )

        assertEquals(1, mapped.entries.size)
        assertEquals(VerificationStatus.SUSPENDED, mapped.entries.single().status)
    }

    @Test
    fun `missing display fields are dropped`() {
        val blankTitle = entry(id = "naat_000017").copy(title = "   ")
        val blankCreator = entry(id = "naat_000018").copy(creator = "")

        val mapped = RegistryMapper.map(asset(blankTitle, blankCreator))

        assertTrue(mapped.entries.isEmpty())
    }

    @Test
    fun `mapper never invents a record`() {
        val mapped = RegistryMapper.map(asset())
        assertTrue(mapped.entries.isEmpty())
        assertNull(mapped.entries.firstOrNull())
        assertNotNull(mapped)
    }
}
