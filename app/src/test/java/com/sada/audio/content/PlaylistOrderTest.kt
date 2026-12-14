package com.sada.audio.content

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistOrderTest {

    private val ids = listOf("a", "b", "c", "d")

    @Test
    fun `moving up swaps with the previous row`() {
        assertEquals(listOf("a", "c", "b", "d"), PlaylistOrder.move(ids, 2, 1))
    }

    @Test
    fun `moving down swaps with the next row`() {
        assertEquals(listOf("a", "c", "b", "d"), PlaylistOrder.move(ids, 1, 2))
    }

    @Test
    fun `moving to the ends keeps every identity exactly once`() {
        val moved = PlaylistOrder.move(ids, 3, 0)
        assertEquals(listOf("d", "a", "b", "c"), moved)
        assertEquals(ids.toSet(), moved.toSet())
        assertEquals(ids.size, moved.size)
    }

    @Test
    fun `invalid or identical indexes are a no-op`() {
        assertEquals(ids, PlaylistOrder.move(ids, -1, 2))
        assertEquals(ids, PlaylistOrder.move(ids, 0, 4))
        assertEquals(ids, PlaylistOrder.move(ids, 2, 2))
        assertEquals(emptyList<String>(), PlaylistOrder.move(emptyList(), 0, 0))
    }

    @Test
    fun `removing a row leaves the rest in order`() {
        assertEquals(listOf("a", "c", "d"), PlaylistOrder.remove(ids, "b"))
        assertEquals(ids, PlaylistOrder.remove(ids, "missing"))
    }
}
