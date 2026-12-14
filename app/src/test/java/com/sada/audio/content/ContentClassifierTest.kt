package com.sada.audio.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentClassifierTest {

    @Test
    fun `naat is recognised as an advisory candidate`() {
        val result = ContentClassifier.classify(
            title = "Naat Sharif - Mustafa",
            creator = "Farhan Ali Qadri"
        )
        assertEquals(ContentCategory.NAAT, result?.category)
        assertTrue((result?.score ?: 0) >= 45)
    }

    @Test
    fun `quran recitation is recognised`() {
        val result = ContentClassifier.classify(
            title = "Surah Ar-Rahman - Beautiful Recitation",
            creator = "Mishary Alafasy"
        )
        assertEquals(ContentCategory.QURAN, result?.category)
    }

    @Test
    fun `lecture is recognised`() {
        val result = ContentClassifier.classify(
            title = "Islamic lecture on patience",
            creator = "Mufti Menk"
        )
        assertEquals(ContentCategory.LECTURE, result?.category)
    }

    @Test
    fun `entertainment markers reduce confidence below the threshold`() {
        val result = ContentClassifier.classify(
            title = "Naat remix slowed reverb bass boosted",
            creator = "DJ"
        )
        assertNull(result)
    }

    @Test
    fun `a generic podcast is not enough`() {
        assertNull(ContentClassifier.classify(title = "Football podcast", creator = "Sports Desk"))
    }

    @Test
    fun `empty metadata never yields a category`() {
        assertNull(ContentClassifier.classify(title = " ", creator = ""))
    }
}
