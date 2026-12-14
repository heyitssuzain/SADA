package com.sada.audio.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassificationConfidenceTest {

    @Test
    fun `strong Quran title is allowed without manual registry approval`() {
        val assessment = ContentClassifier.assess(
            title = "Surah Ar-Rahman - Beautiful Recitation",
            creator = "Mishary Alafasy",
            description = "Quran recitation with translation",
            channel = "Mishary Alafasy",
            categoryHint = ContentCategory.QURAN,
            providerId = "KN4kvIhbLmQ"
        )

        assertEquals(ContentCategory.QURAN, assessment.category)
        assertEquals(ContentClassifier.Decision.ALLOW, assessment.decision)
        assertTrue(assessment.signals.any { it.startsWith("provider-id:") })

        val gateway = IslamicContentGateway(FakeRegistry(emptyList()))
        assertEquals(
            IslamicContentGateway.Authorization.Allowed,
            gateway.authorizePlayback(
                track("KN4kvIhbLmQ", title = "Surah Ar-Rahman", artist = "Mishary Alafasy")
            )
        )
    }

    @Test
    fun `a weak title keyword alone is review`() {
        val assessment = ContentClassifier.assess(
            title = "Mustafa",
            creator = "An unverified uploader"
        )

        assertEquals(ContentCategory.NAAT, assessment.category)
        assertEquals(ContentClassifier.Decision.REVIEW, assessment.decision)
    }

    @Test
    fun `an Islamic channel does not auto approve a neutral title`() {
        val assessment = ContentClassifier.assess(
            title = "Morning reminder",
            creator = "Islamic Channel",
            channel = "Islamic Channel",
            description = "A new video from our channel"
        )

        assertEquals(ContentClassifier.Decision.REVIEW, assessment.decision)
        val gateway = IslamicContentGateway(FakeRegistry(emptyList()))
        assertTrue(
            gateway.authorizePlayback(
                track("not_approved", title = "Morning reminder", artist = "Islamic Channel")
            ) is IslamicContentGateway.Authorization.Denied
        )
    }

    @Test
    fun `irrelevant uploads are blocked even with an Islamic word`() {
        val assessment = ContentClassifier.assess(
            title = "Football podcast with a nasheed intro remix",
            creator = "Sports Desk"
        )

        assertEquals(ContentClassifier.Decision.BLOCK, assessment.decision)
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
        assertEquals(ContentClassifier.Decision.BLOCK, assessment.decision)
        assertFalse(assessment.signals.contains("category-hint"))
    }
}