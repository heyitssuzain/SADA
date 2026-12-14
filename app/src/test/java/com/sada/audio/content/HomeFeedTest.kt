package com.sada.audio.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeFeedTest {

    @Test
    fun `assembler uses only supplied allowed tracks and deduplicates hero`() {
        val naat = track("naat_hero", title = "Naat Sharif")
        val quran = track("quran_hero", title = "Quran Recitation")
        val feed = HomeFeedAssembler.assemble(
            mapOf(
                "naat" to listOf(naat, naat),
                "quran" to listOf(quran),
                "nasheed_ar" to listOf(track("nasheed_ar", title = "Arabic Nasheed"))
            ),
            updatedAtEpochMs = 123L
        )

        assertEquals(123L, feed.updatedAtEpochMs)
        assertFalse(feed.loading)
        assertEquals(3, feed.hero.size)
        assertEquals(1, feed.hero.count { it.id == "naat_hero" })
        assertTrue(feed.rails.any { it.key == "naat" && it.tracks.any { t -> t.id == "naat_hero" } })
        assertTrue(feed.rails.any { it.key == "quran" })
    }

    @Test
    fun `blocked and review results cannot enter a home feed`() {
        val gateway = IslamicContentGateway(FakeRegistry(emptyList()))
        val evaluation = gateway.evaluate(
            listOf(
                track("allowed_home", title = "Naat Sharif"),
                track("review_home", title = "Mustafa"),
                track("block_home", title = "Bollywood song")
            )
        )

        val feed = HomeFeedAssembler.assemble(
            mapOf("naat" to evaluation.approved),
            updatedAtEpochMs = 1L
        )

        assertEquals(listOf("allowed_home"), feed.hero.map { it.id })
        assertFalse(feed.hero.any { it.id == "review_home" || it.id == "block_home" })
    }

    @Test
    fun `hero and rails cache round trip real metadata`() {
        val feed = HomeFeedAssembler.assemble(
            mapOf(
                "naat" to listOf(
                    track("cache_naat", title = "Naat Sharif", artist = "A Reciter").copy(
                        artworkUrl = "https://example.test/art.jpg",
                        durationSeconds = 321,
                        channel = "A Reciter",
                        description = "Naat audio",
                        tags = listOf("naat"),
                        categoryKey = "NAAT"
                    )
                )
            ),
            updatedAtEpochMs = 456L
        )

        val decoded = HomeFeedCacheCodec.decode(HomeFeedCacheCodec.encode(feed))

        assertNotNull(decoded)
        assertEquals(456L, decoded!!.updatedAtEpochMs)
        assertEquals("cache_naat", decoded.hero.single().id)
        assertEquals("https://example.test/art.jpg", decoded.hero.single().artworkUrl)
        assertEquals(321L, decoded.hero.single().durationSeconds)
        assertTrue(decoded.fromCache)
    }

    @Test
    fun `malformed cache is ignored`() {
        assertEquals(null, HomeFeedCacheCodec.decode("not-json"))
        assertEquals(null, HomeFeedCacheCodec.decode(""))
    }
}