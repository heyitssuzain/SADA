package com.sada.audio.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The 13 acceptance scenarios for the content gate, written against the pure gateway so
 * they run on a plain JVM with no Android framework or network.
 */
class IslamicContentGatewayTest {

    @Test
    fun `approved naat is playable`() {
        val gateway = IslamicContentGateway(
            FakeRegistry(listOf(recording("naat_000001", category = ContentCategory.NAAT)))
        )

        assertEquals(
            IslamicContentGateway.Authorization.Allowed,
            gateway.authorizePlayback(track("naat_000001"))
        )
    }

    @Test
    fun `unregistered recording is not playable`() {
        val gateway = IslamicContentGateway(FakeRegistry(emptyList()))
        val result = gateway.authorizePlayback(track("unknown_001"))

        assertTrue(result is IslamicContentGateway.Authorization.Denied)
        assertEquals(
            IslamicContentGateway.DenialReason.NOT_REGISTERED,
            (result as IslamicContentGateway.Authorization.Denied).reason
        )
    }

    @Test
    fun `a mainstream Islamic title does not become approved`() {
        val gateway = IslamicContentGateway(FakeRegistry(emptyList()))
        val discovered = listOf(track("mainstream01", title = "Surah Ar-Rahman", artist = "Some Channel"))

        val evaluation = gateway.evaluate(discovered)

        assertTrue(evaluation.approved.isEmpty())
        assertEquals(1, evaluation.candidates.size)
        assertEquals(ContentCategory.QURAN, evaluation.candidates.single().classification.category)
        assertTrue(gateway.authorizePlayback(evaluation.candidates.single().track) is IslamicContentGateway.Authorization.Denied)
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
    fun `pending recording is blocked`() {
        val gateway = IslamicContentGateway(
            FakeRegistry(listOf(recording("pending0001", status = VerificationStatus.PENDING)))
        )

        assertEquals(
            IslamicContentGateway.DenialReason.PENDING,
            (gateway.authorizePlayback(track("pending0001")) as IslamicContentGateway.Authorization.Denied).reason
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
    fun `evaluate separates approved blocked and advisory candidates`() {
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
            track("candidate01", title = "Naat Sharif", artist = "A reciter"),
            track("entertain01", title = "Bollywood remix slowed reverb", artist = "DJ")
        )

        val evaluation = gateway.evaluate(discovered)

        assertEquals(listOf("approved01"), evaluation.approved.map { it.id })
        assertEquals(listOf("blocked001"), evaluation.blocked.map { it.id })
        assertEquals(listOf("candidate01"), evaluation.candidates.map { it.track.id })
        // The canonical registry metadata wins over the discovered title.
        assertEquals("Reviewed title", evaluation.approved.single().title)
        assertEquals("Reviewed creator", evaluation.approved.single().artist)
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

        assertEquals(1, evaluation.candidates.size)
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
    fun `only approved records are reported as playable or granted`() {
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
