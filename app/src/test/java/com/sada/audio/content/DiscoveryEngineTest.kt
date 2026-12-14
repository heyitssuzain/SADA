package com.sada.audio.content

import com.sada.audio.domain.model.Track
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryEngineTest {

    private class FakeSource(
        private val handler: suspend (query: String, continuation: String?, language: String) ->
            Result<InnerTubeSearchPage>
    ) : DiscoverySource {
        val calls = mutableListOf<Triple<String, String?, String>>()

        override suspend fun page(
            query: String,
            continuation: String?,
            languageCode: String
        ): Result<InnerTubeSearchPage> {
            calls += Triple(query, continuation, languageCode)
            return handler(query, continuation, languageCode)
        }
    }

    @Test
    fun `every requested discovery lane has multiple language-aware queries`() {
        assertEquals(12, DiscoveryLane.entries.size)
        DiscoveryLane.entries.forEach { lane ->
            assertTrue("${lane.label} should fan out", lane.queries.size >= 2)
            assertTrue(lane.queries.all { it.text.isNotBlank() })
        }
        val languages = DiscoveryLane.entries.flatMap { it.queries }.map { it.language }.toSet()
        assertTrue(languages.containsAll(DiscoveryLanguage.entries.toSet()))
    }

    @Test
    fun `arabic and urdu lanes use the correct provider language`() = runTest {
        val source = FakeSource { _, _, language ->
            Result.success(InnerTubeSearchPage(listOf(track("id_$language"))))
        }
        val engine = DiscoveryEngine(source)

        engine.discover(
            listOf(
                DiscoveryQuery("أناشيد إسلامية", DiscoveryLanguage.ARABIC),
                DiscoveryQuery("urdu nasheed", DiscoveryLanguage.URDU),
                DiscoveryQuery("islamic bayan hindi", DiscoveryLanguage.HINDI)
            )
        )

        assertEquals(listOf("ar", "ur", "hi"), source.calls.map { it.third })
    }

    @Test
    fun `results are deduplicated by exact provider video id`() = runTest {
        val shared = track("same_video_1", title = "  Shared   title  ")
        val source = FakeSource { query, _, _ ->
            if (query == "first") {
                Result.success(
                    InnerTubeSearchPage(
                        listOf(shared, track("only_first_1", title = "First only"))
                    )
                )
            } else {
                Result.success(
                    InnerTubeSearchPage(
                        listOf(shared.copy(title = "Duplicate title"), track("only_second"))
                    )
                )
            }
        }

        val page = DiscoveryEngine(source).discover(
            listOf(
                DiscoveryQuery("first", DiscoveryLanguage.ENGLISH),
                DiscoveryQuery("second", DiscoveryLanguage.URDU)
            )
        )

        assertEquals(3, page.tracks.size)
        assertEquals(1, page.tracks.count { it.id == shared.id })
        assertEquals("Shared title", page.tracks.first { it.id == shared.id }.title)
    }

    @Test
    fun `pagination sends the continuation token back for the same query`() = runTest {
        val source = FakeSource { _, continuation, _ ->
            if (continuation == null) {
                Result.success(
                    InnerTubeSearchPage(listOf(track("page_one")), continuation = "token-one")
                )
            } else {
                Result.success(
                    InnerTubeSearchPage(listOf(track("page_two")), continuation = "token-two")
                )
            }
        }
        val engine = DiscoveryEngine(source)
        val query = listOf(DiscoveryQuery("quran", DiscoveryLanguage.ARABIC))

        val first = engine.discover(query)
        val second = engine.discover(query, first.cursor)

        assertEquals("token-one", first.cursor?.tokens?.get("quran"))
        assertEquals("token-one", source.calls[1].second)
        assertEquals("page_two", second.tracks.single().id)
        assertEquals("token-two", second.cursor?.tokens?.get("quran"))
    }

    @Test
    fun `one failed query does not discard successful pages`() = runTest {
        val source = FakeSource { query, _, _ ->
            if (query == "broken") Result.failure(IllegalStateException("offline"))
            else Result.success(InnerTubeSearchPage(listOf(track("good_result"))))
        }

        val page = DiscoveryEngine(source).discover(
            listOf(
                DiscoveryQuery("broken", DiscoveryLanguage.ENGLISH),
                DiscoveryQuery("working", DiscoveryLanguage.URDU)
            )
        )

        assertEquals(listOf("good_result"), page.tracks.map { it.id })
        assertEquals(listOf("broken"), page.failedQueries)
    }

    @Test
    fun `normalization never invents a recording identity`() {
        val normalized = DiscoveryNormalizer.normalize(
            Track(id = " real_id ", title = "  A   title ", artist = "  ")
        )
        assertEquals(" real_id ", normalized.id)
        assertEquals("A title", normalized.title)
        assertEquals("Unknown channel", normalized.artist)
    }

    @Test
    fun `identical discovery pages are cached and expire`() = runTest {
        var calls = 0
        var now = 1_000L
        val source = FakeSource { _, _, _ ->
            calls++
            Result.success(InnerTubeSearchPage(listOf(track("cached_id"))))
        }
        val cache = CachingDiscoverySource(source, ttlMs = 100L, clock = { now })

        cache.page("quran", null, "ar")
        cache.page("quran", null, "ar")
        assertEquals(1, calls)

        now = 5_000L
        cache.page("quran", null, "ar")
        assertEquals(2, calls)
    }
}