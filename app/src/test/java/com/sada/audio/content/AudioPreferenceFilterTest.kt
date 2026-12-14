package com.sada.audio.content

import com.sada.audio.domain.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioPreferenceFilterTest {

    private val verified = setOf("UCverified", "UCfollowed", "UCblocked")

    private fun track(
        id: String,
        channelId: String? = "UCverified",
        artist: String = "Verified Reciter",
        categoryKey: String = "NAAT",
        language: String = "ur"
    ) = Track(
        id = id,
        title = "Naat Sharif $id",
        artist = artist,
        channel = artist,
        channelId = channelId,
        categoryKey = categoryKey,
        language = language
    )

    @Test
    fun `blocked and muted channels are removed`() {
        val prefs = IslamicAudioPreferences(blockedChannels = setOf("UCblocked"))
        assertFalse(
            AudioPreferenceFilter.allows(
                track("a", channelId = "UCblocked"), prefs, verified
            )
        )
        assertTrue(
            AudioPreferenceFilter.allows(track("b"), prefs, verified)
        )
    }

    @Test
    fun `a disabled category removes its lane`() {
        val prefs = IslamicAudioPreferences(
            enabledCategories = DiscoveryLane.entries.map { it.key }.toSet() - "NAAT"
        )
        assertFalse(
            AudioPreferenceFilter.allows(track("a"), prefs, verified)
        )
        assertTrue(
            AudioPreferenceFilter.allows(
                track("b", categoryKey = "QURAN", language = "ar"), prefs, verified
            )
        )
    }

    @Test
    fun `only followed keeps followed channels and people`() {
        val prefs = IslamicAudioPreferences(
            onlyFollowed = true,
            followedChannels = setOf("UCfollowed")
        )
        assertTrue(
            AudioPreferenceFilter.allows(track("a", channelId = "UCfollowed"), prefs, verified)
        )
        assertFalse(
            AudioPreferenceFilter.allows(track("b"), prefs, verified)
        )
        assertTrue(
            AudioPreferenceFilter.allows(
                track("c", channelId = null, artist = "Hafiz Tahir Qadri"),
                prefs.copy(followedReciters = setOf("Hafiz Tahir Qadri")),
                verified
            )
        )
    }

    @Test
    fun `hide unverified requires an exact directory channel id`() {
        val prefs = IslamicAudioPreferences(hideUnverified = true)
        assertTrue(AudioPreferenceFilter.allows(track("a"), prefs, verified))
        assertFalse(
            AudioPreferenceFilter.allows(track("b", channelId = "UCunknown"), prefs, verified)
        )
    }

    @Test
    fun `new discoveries can be turned off without hiding verified channels`() {
        val prefs = IslamicAudioPreferences(includeNewDiscoveries = false)
        assertTrue(AudioPreferenceFilter.allows(track("a"), prefs, verified))
        assertFalse(
            AudioPreferenceFilter.allows(track("b", channelId = "UCunknown"), prefs, verified)
        )
    }

    @Test
    fun `other verified channels can be excluded unless followed`() {
        val prefs = IslamicAudioPreferences(
            includeOtherVerified = false,
            followedChannels = setOf("UCfollowed")
        )
        assertFalse(AudioPreferenceFilter.allows(track("a"), prefs, verified))
        assertTrue(
            AudioPreferenceFilter.allows(track("b", channelId = "UCfollowed"), prefs, verified)
        )
    }

    @Test
    fun `ranking puts followed first then verified`() {
        val prefs = IslamicAudioPreferences(followedChannels = setOf("UCfollowed"))
        val ranked = AudioPreferenceFilter.rank(
            listOf(
                track("plain", channelId = "UCunknown"),
                track("verified"),
                track("followed", channelId = "UCfollowed")
            ),
            prefs,
            verified
        )
        assertEquals(listOf("followed", "verified", "plain"), ranked.map { it.id })
    }
}
