package com.foss.clock

import com.foss.clock.data.backup.BackupAlarm
import com.foss.clock.data.backup.BackupPrefs
import com.foss.clock.data.backup.BackupPreset
import com.foss.clock.data.backup.BackupSerializer
import com.foss.clock.data.backup.FalarmyBackup
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupSerializerTest {

    @Test
    fun roundTripFullBackup() {
        val backup = FalarmyBackup(
            version = 1,
            alarms = listOf(
                BackupAlarm(
                    hour = 7,
                    minute = 15,
                    repeatDaysBitmask = 0b0011111,
                    label = "Workday",
                    wakeUpCheckMinutes = 5,
                    coverPhotoPath = "/data/cover.jpg",
                    customMessage = "Time to move",
                    lowerVolumeOnTouch = true,
                    lowerVolumeOnTouchPercent = 25
                )
            ),
            presets = listOf(
                BackupPreset(label = "Tea", durationMillis = 180_000L, sortOrder = 0)
            ),
            prefs = BackupPrefs(
                useDynamicColor = false,
                forceSpeakerForAlarms = true,
                showMiniTimer = true,
                autoStartPresets = true
            )
        )

        val encoded = BackupSerializer.encode(backup)
        val decoded = BackupSerializer.decode(encoded)
        assertEquals(backup, decoded)
    }

    @Test
    fun decode_ignoresUnknownKeysAndAppliesDefaults() {
        val raw = """
            {
              "version": 2,
              "futureField": "ignored",
              "alarms": [
                { "hour": 6, "minute": 45, "extraAlarmProp": true }
              ],
              "prefs": { "useDynamicColor": true }
            }
        """.trimIndent()

        val decoded = BackupSerializer.decode(raw)
        assertEquals(2, decoded.version)
        assertEquals(1, decoded.alarms.size)
        assertEquals(6, decoded.alarms.first().hour)
        assertEquals(45, decoded.alarms.first().minute)
        assertEquals(85, decoded.alarms.first().volumePercent)
        assertEquals(true, decoded.prefs.useDynamicColor)
        assertEquals(0, decoded.alarms.first().speakTimeIntervalSeconds)
        assertEquals(false, decoded.alarms.first().lowerVolumeOnTouch)
        assertEquals(0, decoded.alarms.first().lowerVolumeOnTouchPercent)
    }

    @Test
    fun decode_malformedJson_throwsSerializationException() {
        assertThrows(SerializationException::class.java) {
            BackupSerializer.decode("{invalid json")
        }
    }
}
