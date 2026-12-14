package com.sada.audio.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentClassifierTest {

    @Test
    fun `naat is allowed by strong title metadata`() {
        val result = ContentClassifier.classify(
            title = "Naat Sharif - Mustafa",
            creator = "Farhan Ali Qadri"
        )
        assertEquals(ContentCategory.NAAT, result?.category)
        assertEquals(ContentClassifier.Decision.ALLOW, result?.decision)
    }

    @Test
    fun `quran recitation is allowed`() {
        val result = ContentClassifier.classify(
            title = "Surah Ar-Rahman - Beautiful Recitation",
            creator = "Mishary Alafasy"
        )
        assertEquals(ContentCategory.QURAN, result?.category)
        assertEquals(ContentClassifier.Decision.ALLOW, result?.decision)
    }

    @Test
    fun `lecture is allowed by an Islamic lecture phrase`() {
        val result = ContentClassifier.classify(
            title = "Islamic lecture on patience",
            creator = "Mufti Menk"
        )
        assertEquals(ContentCategory.LECTURE, result?.category)
        assertEquals(ContentClassifier.Decision.ALLOW, result?.decision)
    }

    @Test
    fun `an edited naat is review not playable`() {
        val result = ContentClassifier.classify(
            title = "Naat remix slowed reverb bass boosted",
            creator = "DJ"
        )
        assertEquals(ContentClassifier.Decision.REVIEW, result?.decision)
        assertTrue(result?.decision != ContentClassifier.Decision.ALLOW)
    }

    @Test
    fun `a generic sports podcast is blocked`() {
        assertEquals(
            ContentClassifier.Decision.BLOCK,
            ContentClassifier.assess(title = "Football podcast", creator = "Sports Desk").decision
        )
        assertNull(ContentClassifier.classify(title = "Football podcast", creator = "Sports Desk"))
    }

    @Test
    fun `empty metadata never yields a category`() {
        assertNull(ContentClassifier.classify(title = " ", creator = ""))
    }
}