package com.foss.clock

import com.foss.clock.domain.alarm.BundledAlarmSounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BundledAlarmSoundsTest {

    @Test
    fun singleBundledSound_roundTripsAndDescribes() {
        val token = BundledAlarmSounds.tracks.first().uriToken
        val encoded = BundledAlarmSounds.encodeSelection(listOf(token), isRandom = false)
        assertEquals(token, encoded)
        assertEquals("Forever Young - AudioCoffee", BundledAlarmSounds.describeSelection(encoded))
    }

    @Test
    fun multiSelectRandom_encodesAndPicksFromSelection() {
        val uris = listOf("bundled:forever_young", "bundled:sparks", "bundled:glow")
        val encoded = BundledAlarmSounds.encodeSelection(uris, isRandom = true)
        assertEquals("Random (3 sounds)", BundledAlarmSounds.describeSelection(encoded))

        val picked = BundledAlarmSounds.pickToken(encoded, Random(123))
        assertTrue(picked in uris)
    }

    @Test
    fun emptySelection_returnsNullDefault() {
        assertNull(BundledAlarmSounds.encodeSelection(emptyList(), isRandom = false))
        assertEquals("Default Alarm Sound", BundledAlarmSounds.describeSelection(null))
        assertNull(BundledAlarmSounds.pickToken(null))
    }

    @Test
    fun findByTokenAndCustomUri_behaveAsExpected() {
        assertEquals("sparks", BundledAlarmSounds.findByToken("bundled:sparks")?.id)
        assertNull(BundledAlarmSounds.findByToken("bundled:does_not_exist"))
        assertNull(BundledAlarmSounds.findByToken("content://media/external/audio/1"))

        val customUri = "content://media/external/audio/42"
        assertEquals("Custom Audio File", BundledAlarmSounds.describeSelection(customUri))
        assertEquals(customUri, BundledAlarmSounds.pickToken(customUri))

        val parsed = BundledAlarmSounds.parseSelection("random:bundled:glow||bundled:cooking|")
        assertTrue(parsed.isRandom)
        assertEquals(listOf("bundled:glow", "bundled:cooking"), parsed.uris)
    }

    @Test
    fun describeSelection_resolvesCustomTrackTitleMap() {
        val token = "custom:abcd1234_morning_jam.mp3"
        assertEquals(
            "Morning Jam",
            BundledAlarmSounds.describeSelection(token, mapOf(token to "Morning Jam"))
        )
        assertEquals(
            "Missing custom tune (using default)",
            BundledAlarmSounds.describeSelection(token)
        )
    }

    @Test
    fun removeToken_updatesSingleAndRandomSelections() {
        val customToken = "custom:abcd1234_morning_jam.mp3"
        assertNull(BundledAlarmSounds.removeToken(customToken, customToken))
        assertEquals(
            "bundled:sparks",
            BundledAlarmSounds.removeToken("bundled:sparks", customToken)
        )
        assertEquals(
            "random:bundled:sparks",
            BundledAlarmSounds.removeToken("random:bundled:sparks|$customToken", customToken)
        )
        assertEquals(
            "random:bundled:sparks|bundled:glow",
            BundledAlarmSounds.removeToken(
                "random:bundled:sparks|$customToken|bundled:glow",
                customToken
            )
        )
        assertNull(BundledAlarmSounds.removeToken("random:$customToken", customToken))
    }
}
