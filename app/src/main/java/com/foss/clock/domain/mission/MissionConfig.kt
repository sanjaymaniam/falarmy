package com.foss.clock.domain.mission

import kotlinx.serialization.Serializable

@Serializable
enum class Difficulty {
    EASY,
    MEDIUM,
    HARD
}

@Serializable
sealed interface MissionConfig {
    @Serializable
    data class Math(
        val difficulty: Difficulty = Difficulty.MEDIUM,
        val problemCount: Int = 3
    ) : MissionConfig

    @Serializable
    data class Nfc(
        val allowedTagUids: List<String>, // Uppercase hex UIDs
        val tagLabels: Map<String, String> = emptyMap()
    ) : MissionConfig

    @Serializable
    data class StepCount(
        val targetSteps: Int = 30
    ) : MissionConfig
}
