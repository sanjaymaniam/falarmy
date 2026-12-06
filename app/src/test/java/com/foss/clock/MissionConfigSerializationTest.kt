package com.foss.clock

import com.foss.clock.data.backup.BackupSerializer
import com.foss.clock.domain.mission.Difficulty
import com.foss.clock.domain.mission.MissionConfig
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Test

class MissionConfigSerializationTest {
    @Test
    fun roundTripMissionChain() {
        val missions: List<MissionConfig> = listOf(
            MissionConfig.StepCount(targetSteps = 25),
            MissionConfig.Nfc(
                allowedTagUids = listOf("04A1B2C3D4E5F6"),
                tagLabels = mapOf("04A1B2C3D4E5F6" to "Bathroom Mirror")
            ),
            MissionConfig.Math(difficulty = Difficulty.MEDIUM, problemCount = 3)
        )

        val encoded = BackupSerializer.json.encodeToString(missions)
        val decoded = BackupSerializer.json.decodeFromString<List<MissionConfig>>(encoded)
        assertEquals(missions, decoded)
    }
}
