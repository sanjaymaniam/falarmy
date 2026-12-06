package com.foss.clock

import com.foss.clock.data.backup.BackupAlarm
import com.foss.clock.data.backup.BackupPrefs
import com.foss.clock.data.backup.BackupPreset
import com.foss.clock.data.backup.BackupSerializer
import com.foss.clock.data.backup.FalarmyBackup
import org.junit.Assert.assertEquals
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
                    wakeUpCheckMinutes = 5
                )
            ),
            presets = listOf(
                BackupPreset(label = "Tea", durationMillis = 180_000L, sortOrder = 0)
            ),
            prefs = BackupPrefs(
                useDynamicColor = false,
                forceSpeakerForAlarms = true,
                showMiniTimer = true,
                autoStartPresets = true,
                muteGraceSeconds = 30
            )
        )

        val encoded = BackupSerializer.encode(backup)
        val decoded = BackupSerializer.decode(encoded)
        assertEquals(backup, decoded)
    }
}
