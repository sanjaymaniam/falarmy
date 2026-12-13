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
    }
}
