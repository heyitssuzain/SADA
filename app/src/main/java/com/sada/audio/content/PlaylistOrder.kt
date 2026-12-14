package com.sada.audio.content

/**
 * Pure ordering rules for a locally saved playlist.
 *
 * Room persists the result; this object only decides the new order. Keeping it out of the
 * composable means the move-up/move-down behaviour can be checked without a database.
 */
object PlaylistOrder {

    /** Moves the item at [from] to [to]. Invalid indexes return the original list unchanged. */
    fun move(ids: List<String>, from: Int, to: Int): List<String> {
        if (from !in ids.indices || to !in ids.indices || from == to) return ids
        val reordered = ids.toMutableList()
        reordered.add(to, reordered.removeAt(from))
        return reordered
    }

    /** Removes one identity without disturbing the order of the rest. */
    fun remove(ids: List<String>, id: String): List<String> = ids.filterNot { it == id }
}
