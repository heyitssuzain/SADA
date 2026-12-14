package com.sada.audio.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassificationConfidenceTest {

    @Test
    fun `several independent signals produce a high confidence candidate but no approval`() {
        val assessment = ContentClassifier.assess(
            title = "Surah Ar-Rahman - Beautiful Recitation",
            creator = "Mishary Alafasy",
            description = "Quran recitation with translation",
            channel = "Mishary Alafasy",
            categoryHint = ContentCategory.QURAN,
            providerId = "KN4kvIhbLmQ"
        )

        assertEquals(ContentCategory.QURAN, assessment.category)
        assertEquals(ContentClassifier.Confidence.HIGH_CONFIDENCE_CANDIDATE, assessment.confidence)
        assertTrue(assessment.signals.any { it.startsWith("provider-id:") })

        val gateway = IslamicContentGateway(FakeRegistry(emptyList()))
        val evaluation = gateway.evaluate(
            listOf(track("KN4kvIhbLmQ", title = "Surah Ar-Rahman", artist = "Mishary Alafasy")),
            categoryHint = ContentCategory.QURAN
        )
        assertTrue(evaluation.approved.isEmpty())
        assertTrue(
            gateway.authorizePlayback(track("KN4kvIhbLmQ")) is
                IslamicContentGateway.Authorization.Denied
        )
    }

    @Test
    fun `a title keyword alone is only needs review`() {
        val assessment = ContentClassifier.assess(
            title = "Naat Sharif",
            creator = "An unverified uploader"
        )

        assertEquals(ContentCategory.NAAT, assessment.category)
        assertEquals(ContentClassifier.Confidence.NEEDS_REVIEW, assessment.confidence)
    }

    @Test
    fun `a known creator does not approve an exact recording`() {
        val gateway = IslamicContentGateway(FakeRegistry(emptyList()))
        val evaluation = gateway.evaluate(
            listOf(track("not_registered", title = "Naat Sharif", artist = "Farhan Ali Qadri"))
        )

        assertTrue(evaluation.approved.isEmpty())
        assertEquals(1, evaluation.candidates.size)
    }

    @Test
    fun `irrelevant uploads are rejected even with an Islamic word`() {
        val assessment = ContentClassifier.assess(
            title = "Football podcast with a nasheed intro remix",
            creator = "Sports Desk"
        )

        assertEquals(ContentClassifier.Confidence.REJECTED, assessment.confidence)
        assertNull(
            ContentClassifier.classify(
                title = "Football podcast with a nasheed intro remix",
                creator = "Sports Desk"
            )
        )
    }

    @Test
    fun `category hints cannot conjure a category from unrelated text`() {
        val assessment = ContentClassifier.assess(
            title = "Morning travel vlog",
            creator = "A channel",
            categoryHint = ContentCategory.QURAN
        )

        assertNull(assessment.category)
        assertEquals(ContentClassifier.Confidence.REJECTED, assessment.confidence)
        assertFalse(assessment.signals.contains("category-hint"))
    }
}