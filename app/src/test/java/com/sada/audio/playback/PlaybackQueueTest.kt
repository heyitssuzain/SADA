package com.sada.audio.playback

import com.sada.audio.domain.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PlaybackQueueTest {

    private fun track(id: String) = Track(id = id, title = id, artist = "artist")

    private val a = track("a")
    private val b = track("b")
    private val c = track("c")

    @Test
    fun `select keeps the requested order and finds the tapped track`() {
        val selection = PlaybackQueue.select(track = b, requested = listOf(a, b, c), shuffle = false)

        assertEquals(listOf(a, b, c), selection.queue)
        assertEquals(listOf(a, b, c), selection.originalQueue)
        assertEquals(1, selection.currentIndex)
    }

    @Test
    fun `select appends a track missing from the playlist`() {
        val selection = PlaybackQueue.select(track = c, requested = listOf(a, b), shuffle = false)

        assertEquals(listOf(a, b, c), selection.queue)
        assertEquals(2, selection.currentIndex)
    }

    @Test
    fun `select shuffle preserves the set and the current track`() {
        val queue = (1..20).map { track("t$it") }
        val current = queue[7]
        val selection = PlaybackQueue.select(
            track = current,
            requested = queue,
            shuffle = true,
            random = Random(4)
        )

        assertEquals(queue.toSet(), selection.queue.toSet())
        assertEquals(current.id, selection.queue[selection.currentIndex].id)
    }

    @Test
    fun `insert next places a track after the current item without moving the cursor`() {
        val updated = PlaybackQueue.insertNext(listOf(a, b, c), currentIndex = 0, track = track("new"))

        assertEquals(listOf(a.id, "new", b.id, c.id), updated.map { it.id })
    }

    @Test
    fun `auto advance moves forward then stops`() {
        assertEquals(1, PlaybackQueue.autoAdvanceIndex(0, 3, RepeatMode.OFF))
        assertEquals(2, PlaybackQueue.autoAdvanceIndex(1, 3, RepeatMode.OFF))
        assertNull(PlaybackQueue.autoAdvanceIndex(2, 3, RepeatMode.OFF))
    }

    @Test
    fun `repeat all wraps and repeat one does not`() {
        assertEquals(0, PlaybackQueue.autoAdvanceIndex(2, 3, RepeatMode.ALL))
        assertNull(PlaybackQueue.autoAdvanceIndex(2, 3, RepeatMode.ONE))
    }

    @Test
    fun `manual next only wraps with repeat all`() {
        assertNull(PlaybackQueue.manualNextIndex(2, 3, RepeatMode.ONE))
        assertEquals(0, PlaybackQueue.manualNextIndex(2, 3, RepeatMode.ALL))
        assertNull(PlaybackQueue.manualNextIndex(0, 0, RepeatMode.ALL))
    }

    @Test
    fun `previous stops at the start of the queue`() {
        assertNull(PlaybackQueue.previousIndex(0, 3))
        assertEquals(1, PlaybackQueue.previousIndex(2, 3))
        assertNull(PlaybackQueue.previousIndex(0, 0))
    }

    @Test
    fun `shuffle rebuilds with the current track first and every other track once`() {
        val original = listOf(a, b, c)
        val shuffled = PlaybackQueue.shuffledWithCurrentFirst(original, b, Random(9))

        assertEquals(b.id, shuffled.first().id)
        assertEquals(original.toSet(), shuffled.toSet())
        assertEquals(original.size, shuffled.size)
        assertTrue(shuffled.drop(1).none { it.id == b.id })
    }
}
