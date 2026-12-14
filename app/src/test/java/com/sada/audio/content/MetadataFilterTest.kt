package com.sada.audio.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class MetadataFilterTest {

    private fun assessment(
        title: String,
        description: String = "",
        channel: String = "Unknown channel",
        tags: List<String> = emptyList()
    ) = ContentClassifier.assess(
        title = title,
        creator = channel,
        description = description,
        channel = channel,
        tags = tags
    )

    @Test
    fun `naat sharif is allowed`() {
        assertEquals(
            ContentClassifier.Decision.ALLOW,
            assessment("Naat Sharif - Ya Mustafa", channel = "Farhan Ali Qadri").decision
        )
    }

    @Test
    fun `unfamiliar Arabic nasheed is allowed by its Arabic title`() {
        assertEquals(
            ContentClassifier.Decision.ALLOW,
            assessment("أنشودة إسلامية جميلة", channel = "قناة غير معروفة").decision
        )
    }

    @Test
    fun `Urdu nasheed and Roman Urdu variants are allowed`() {
        assertEquals(
            ContentClassifier.Decision.ALLOW,
            assessment("Urdu Nasheed - No Music", channel = "New Uploader").decision
        )
        assertEquals(
            ContentClassifier.Decision.ALLOW,
            assessment("Nashid without music", channel = "New Uploader").decision
        )
    }

    @Test
    fun `quran recitation and tilawat are allowed`() {
        assertEquals(
            ContentClassifier.Decision.ALLOW,
            assessment("Qur'an Tilawat - Surah Ar-Rahman").decision
        )
        assertEquals(
            ContentClassifier.Decision.ALLOW,
            assessment("Quran Recitation", channel = "Unfamiliar Qari").decision
        )
    }

    @Test
    fun `bayan and taqreer are recognized as spoken Islamic content`() {
        assertEquals(
            ContentClassifier.Decision.ALLOW,
            assessment("Islamic Bayan on patience", channel = "Local Masjid").decision
        )
        assertEquals(
            ContentClassifier.Decision.ALLOW,
            assessment("Taqreer: Lessons from Seerah", channel = "New Speaker").decision
        )
    }

    @Test
    fun `dua durood hamd manqabat and zikr are allowed`() {
        assertEquals(ContentClassifier.Decision.ALLOW, assessment("Dua Qunoot").decision)
        assertEquals(ContentClassifier.Decision.ALLOW, assessment("Darood Sharif").decision)
        assertEquals(ContentClassifier.Decision.ALLOW, assessment("Hamd o Sana").decision)
        assertEquals(ContentClassifier.Decision.ALLOW, assessment("Manqabat e Sahaba").decision)
        assertEquals(ContentClassifier.Decision.ALLOW, assessment("Zikr Allah").decision)
    }

    @Test
    fun `mainstream song that only mentions Quran in its description is not allowed`() {
        val result = assessment(
            title = "New single - Midnight Drive",
            description = "A new song. The visuals include a Quran and a naat reference.",
            channel = "Mainstream Records"
        )

        assertNotEquals(ContentClassifier.Decision.ALLOW, result.decision)
        assertEquals(ContentClassifier.Decision.REVIEW, result.decision)
    }

    @Test
    fun `bollywood song mentioning Quran in its description is blocked`() {
        val result = assessment(
            title = "Bollywood romantic song",
            description = "Features Quran and naat in the background",
            channel = "Film Music"
        )

        assertEquals(ContentClassifier.Decision.BLOCK, result.decision)
    }

    @Test
    fun `anime OST and DJ remixes are blocked`() {
        assertEquals(ContentClassifier.Decision.BLOCK, assessment("Anime OST").decision)
        assertEquals(ContentClassifier.Decision.BLOCK, assessment("DJ remix").decision)
        assertEquals(ContentClassifier.Decision.BLOCK, assessment("Dua Lipa - Levitating").decision)
    }

    @Test
    fun `a naat is not rejected by generic audio metadata`() {
        val result = assessment(
            title = "Naat Sharif",
            description = "Official audio song mp3 music video available",
            channel = "Naat uploader"
        )

        assertEquals(ContentClassifier.Decision.ALLOW, result.decision)
    }

    @Test
    fun `edited naat conflicts require review`() {
        val result = assessment(
            title = "Naat Sharif remix slowed reverb",
            description = "Naat audio",
            channel = "Unknown editor"
        )

        assertEquals(ContentClassifier.Decision.REVIEW, result.decision)
    }

    @Test
    fun `an Islamic channel alone cannot approve a neutral title`() {
        val result = assessment(
            title = "Weekly update",
            description = "New video from our channel",
            channel = "Islamic Channel"
        )

        assertEquals(ContentClassifier.Decision.REVIEW, result.decision)
    }

    @Test
    fun `tags can support a category but cannot replace title evidence`() {
        val result = assessment(
            title = "Episode 12",
            description = "A new conversation",
            channel = "A channel",
            tags = listOf("quran", "islamic lecture")
        )

        assertEquals(ContentClassifier.Decision.REVIEW, result.decision)
    }
}