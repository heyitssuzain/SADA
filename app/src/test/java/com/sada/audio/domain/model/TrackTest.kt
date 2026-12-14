package com.sada.audio.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackTest {

    @Test
    fun `unknown duration is shown honestly`() {
        assertEquals("--:--", Track(id = "x", title = "x", artist = "x").formattedDuration)
    }

    @Test
    fun `duration is formatted as minutes and seconds`() {
        assertEquals(
            "1:05",
            Track(id = "x", title = "x", artist = "x", durationSeconds = 65).formattedDuration
        )
        assertEquals(
            "62:00",
            Track(id = "x", title = "x", artist = "x", durationSeconds = 3720).formattedDuration
        )
    }

    @Test
    fun `provider defaults to the only supported provider`() {
        assertEquals("YOUTUBE", Track(id = "x", title = "x", artist = "x").provider)
    }
}
