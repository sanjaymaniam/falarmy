package com.foss.clock.domain.mission

import com.foss.clock.data.backup.BackupSerializer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString

sealed interface MissionRunnerState {
    data object Empty : MissionRunnerState
    data class Active(
        val index: Int,
        val total: Int,
        val config: MissionConfig
    ) : MissionRunnerState

    data object Completed : MissionRunnerState
}

/**
 * Sequential state machine stepping through an alarm's ordered [List]<[MissionConfig]>.
 */
class MissionRunner(
    private val missions: List<MissionConfig>,
    initialIndex: Int = 0
) {
    private val _state = MutableStateFlow(computeState(initialIndex))
    val state: StateFlow<MissionRunnerState> = _state.asStateFlow()

    fun advance(): MissionRunnerState {
        val current = _state.value
        val nextIndex = when (current) {
            is MissionRunnerState.Active -> current.index + 1
            MissionRunnerState.Empty -> missions.size
            MissionRunnerState.Completed -> missions.size
        }
        val nextState = computeState(nextIndex)
        _state.value = nextState
        return nextState
    }

    private fun computeState(index: Int): MissionRunnerState {
        if (missions.isEmpty()) return MissionRunnerState.Empty
        if (index < 0) return MissionRunnerState.Active(0, missions.size, missions[0])
        if (index >= missions.size) return MissionRunnerState.Completed
        return MissionRunnerState.Active(index, missions.size, missions[index])
    }

    companion object {
        fun parseMissions(missionsJson: String): List<MissionConfig> =
            runCatching {
                BackupSerializer.json.decodeFromString<List<MissionConfig>>(missionsJson)
            }.getOrDefault(emptyList())

        fun encodeMissions(missions: List<MissionConfig>): String =
            BackupSerializer.json.encodeToString(missions)
    }
}
