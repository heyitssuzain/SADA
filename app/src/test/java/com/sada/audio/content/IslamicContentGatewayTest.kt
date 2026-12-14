package com.sada.audio.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Playback acceptance tests for the metadata-based policy.
 *
 * A strong Islamic title is playable without a per-recording registry entry. Explicit registry
 * suspensions/rejections still override metadata, and REVIEW/BLOCK results never play.
 */
class IslamicContentGatewayTest {

    @Test
    fun `registry-approved naat is playable`() {
        val gateway = IslamicContentGateway(
            FakeRegistry(listOf(recording("naat_000001", category = ContentCategory.NAAT)))
        )

        assertEquals(
            IslamicContentGateway.Authorization.Allowed,
            gateway.authorizePlayback(track("naat_000001"))
        )
    }

    @Test
    fun `unregistered neutral recording is not playable`() {
        val gateway = IslamicContentGateway(FakeRegistry(emptyList()))
        val result = gateway.authorizePlayback(track("unknown_001"))

        assertTrue(result is IslamicContentGateway.Authorization.Denied)
        assertEquals(
            IslamicContentGateway.DenialReason.METADATA_NEEDS_REVIEW,
            (result as IslamicContentGateway.Authorization.Denied).reason
        )
    }

    @Test
    fun `strong Islamic title is dynamically playable without registry approval`() {
        val gateway = IslamicContentGateway(FakeRegistry(emptyList()))
        val discovered = track("dynamic001", title = "Quran Recitation - Surah Yaseen")

        assertEquals(
            IslamicContentGateway.Authorization.Allowed,
            gateway.authorizePlayback(discovered)
        )
        assertEquals(ContentCategory.QURAN, gateway.categoryOf(discovered))
    }

    @Test
    fun `streaming dynamic discovery is not downloadable`() {
        val gateway = IslamicContentGateway(FakeRegistry(emptyList()))
        val discovered = track("dynamic002", title = "Arabic Nasheed")

        assertTrue(gateway.authorizePlayback(discovered) is IslamicContentGateway.Authorization.Allowed)
        assertEquals(
            IslamicContentGateway.DenialReason.OFFLINE_NOT_PERMITTED,
            (gateway.authorizeDownload(discovered) as IslamicContentGateway.Authorization.Denied).reason
        )
    }

    @Test
    fun `rejected recording is blocked`() {
        val gateway = IslamicContentGateway(
            FakeRegistry(listOf(recording("rejected001", status = VerificationStatus.REJECTED)))
        )
        val result = gateway.authorizePlayback(track("rejected001"))

        assertEquals(
            IslamicContentGateway.DenialReason.REJECTED,
            (result as IslamicContentGateway.Authorization.Denied).reason
        )
    }

    @Test
    fun `suspended recording is blocked from playback and download`() {
        val gateway = IslamicContentGateway(
            FakeRegistry(
                listOf(
                    recording(
                        "suspended01",
                        status = VerificationStatus.SUSPENDED,
                        offline = OfflinePermission.GRANTED
                    )
                )
            )
        )

        val playback = gateway.authorizePlayback(track("suspended01"))
        val download = gateway.authorizeDownload(track("suspended01"))

        assertEquals(
            IslamicContentGateway.DenialReason.SUSPENDED,
            (playback as IslamicContentGateway.Authorization.Denied).reason
        )
        assertEquals(
            IslamicContentGateway.DenialReason.SUSPENDED,
            (download as IslamicContentGateway.Authorization.Denied).reason
        )
    }

    @Test
    fun `a registry suspension overrides strong title metadata`() {
        val gateway = IslamicContentGateway(
            FakeRegistry(
                listOf(
                    recording(
                        "suspended02",
                        status = VerificationStatus.SUSPENDED,
                        title = "Naat Sharif"
                    )
                )
            )
        )

        assertEquals(
            IslamicContentGateway.DenialReason.SUSPENDED,
            (gateway.authorizePlayback(track("suspended02", title = "Naat Sharif")) as
                IslamicContentGateway.Authorization.Denied).reason
        )
    }

    @Test
    fun `pending recording is blocked`() {
        val gateway = IslamicContentGateway(
            FakeRegistry(listOf(recording("pending0001", status = VerificationStatus.PENDING)))
        )

        assertEquals(
            IslamicContentGateway.DenialReason.PENDING,
            (gateway.authorizePlayback(track("pending0001")) as
                IslamicContentGateway.Authorization.Denied).reason
        )
    }

    @Test
    fun `provider mismatch is rejected`() {
        val gateway = IslamicContentGateway(FakeRegistry(listOf(recording("naat_000002"))))
        val result = gateway.authorizePlayback(track("naat_000002", provider = "SOMETHING_ELSE"))

        assertEquals(
            IslamicContentGateway.DenialReason.PROVIDER_MISMATCH,
            (result as IslamicContentGateway.Authorization.Denied).reason
        )
    }

    @Test
    fun `approved stream without an offline grant cannot be downloaded`() {
        val gateway = IslamicContentGateway(
            FakeRegistry(listOf(recording("naat_000003", offline = OfflinePermission.NOT_PERMITTED)))
        )

        assertTrue(gateway.authorizePlayback(track("naat_000003")) is IslamicContentGateway.Authorization.Allowed)

        val download = gateway.authorizeDownload(track("naat_000003"))
        assertEquals(
            IslamicContentGateway.DenialReason.OFFLINE_NOT_PERMITTED,
            (download as IslamicContentGateway.Authorization.Denied).reason
        )
    }

    @Test
    fun `approved download requires an explicit per-recording grant`() {
        val gateway = IslamicContentGateway(
            FakeRegistry(listOf(recording("naat_000004", offline = OfflinePermission.GRANTED)))
        )

        assertEquals(
            IslamicContentGateway.Authorization.Allowed,
            gateway.authorizeDownload(track("naat_000004"))
        )
        assertTrue(gateway.offlineGranted("naat_000004"))
    }

    @Test
    fun `evaluate separates playable review and blocked results`() {
        val gateway = IslamicContentGateway(
            FakeRegistry(
                listOf(
                    recording("approved01", category = ContentCategory.QURAN),
                    recording("blocked001", status = VerificationStatus.SUSPENDED)
                )
            )
        )
        val discovered = listOf(
            track("approved01", title = "Different title", artist = "Different artist"),
            track("blocked001"),
            track("dynamic01", title = "Naat Sharif", artist = "A reciter"),
            track("review001", title = "Mustafa", artist = "Unknown uploader"),
            track("entertain01", title = "Bollywood remix slowed reverb", artist = "DJ")
        )

        val evaluation = gateway.evaluate(discovered)

        assertEquals(listOf("approved01", "dynamic01"), evaluation.approved.map { it.id })
        assertEquals(listOf("blocked001", "entertain01"), evaluation.blocked.map { it.id })
        assertEquals(listOf("review001"), evaluation.candidates.map { it.track.id })
        assertEquals("Reviewed title", evaluation.approved.first().title)
        assertEquals(ContentCategory.NAAT, evaluation.approved.last().categoryKey?.let(ContentCategory::fromKey))
    }

    @Test
    fun `evaluate never duplicates an identity`() {
        val gateway = IslamicContentGateway(FakeRegistry(emptyList()))
        val evaluation = gateway.evaluate(
            listOf(
                track("dupe000001", title = "Naat Sharif", artist = "A"),
                track("dupe000001", title = "Naat Sharif", artist = "A")
            )
        )

        assertEquals(1, evaluation.approved.size)
        assertEquals("dupe000001", evaluation.approved.single().id)
    }

    @Test
    fun `re-resolving the same identity keeps the same decision`() {
        val gateway = IslamicContentGateway(
            FakeRegistry(
                listOf(
                    recording(
                        "stable00001",
                        category = ContentCategory.LECTURE,
                        offline = OfflinePermission.GRANTED
                    )
                )
            )
        )
        val entry = track("stable00001")

        repeat(5) {
            assertEquals(
                IslamicContentGateway.Authorization.Allowed,
                gateway.authorizePlayback(entry)
            )
            assertEquals(
                IslamicContentGateway.Authorization.Allowed,
                gateway.authorizeDownload(entry)
            )
            assertEquals(ContentCategory.LECTURE, gateway.categoryOf(entry.id))
            assertTrue(gateway.isApproved(entry.id))
        }
    }

    @Test
    fun `only approved records are reported as granted`() {
        val gateway = IslamicContentGateway(
            FakeRegistry(
                listOf(
                    recording("approved02"),
                    recording("pending0002", status = VerificationStatus.PENDING)
                )
            )
        )

        assertTrue(gateway.isApproved("approved02"))
        assertFalse(gateway.isApproved("pending0002"))
        assertFalse(gateway.offlineGranted("unknown")) // default is denied, never granted
    }
}