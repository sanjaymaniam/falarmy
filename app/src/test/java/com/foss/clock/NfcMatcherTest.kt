package com.foss.clock

import com.foss.clock.domain.mission.MissionConfig
import com.foss.clock.domain.mission.NfcMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NfcMatcherTest {

    @Test
    fun bytesToHex_formatsUppercase() {
        val bytes = byteArrayOf(0x04, 0xA1.toByte(), 0xB2.toByte(), 0x0F)
        assertEquals("04A1B20F", NfcMatcher.bytesToHex(bytes))
    }

    @Test
    fun matches_supportsBackupTagsAndCaseInsensitiveUid() {
        val config = MissionConfig.Nfc(
            allowedTagUids = listOf("04A1B2C3", "DEADBEEF"),
            tagLabels = mapOf("04A1B2C3" to "Bathroom", "DEADBEEF" to "Backup")
        )

        assertTrue(NfcMatcher.matches("04a1b2c3", config))
        assertTrue(NfcMatcher.matches("DEADBEEF", config))
        assertFalse(NfcMatcher.matches("12345678", config))
    }
}
