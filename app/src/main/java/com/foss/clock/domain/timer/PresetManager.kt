package com.foss.clock.domain.timer

import com.foss.clock.data.db.TimerDao
import com.foss.clock.data.db.TimerPresetEntity
import kotlinx.coroutines.flow.Flow

/**
 * Manages One UI-style circular timer presets and seeds defaults on first launch.
 */
class PresetManager(private val timerDao: TimerDao) {

    val presets: Flow<List<TimerPresetEntity>> = timerDao.observePresets()

    suspend fun ensureDefaultsSeeded() {
        if (timerDao.getPresetCount() > 0) return
        val defaults = listOf(
            TimerPresetEntity(label = "", durationMillis = 10 * 60_000L, sortOrder = 0),
            TimerPresetEntity(label = "", durationMillis = 15 * 60_000L, sortOrder = 1),
            TimerPresetEntity(label = "", durationMillis = 30 * 60_000L, sortOrder = 2)
        )
        defaults.forEach { timerDao.upsertPreset(it) }
    }

    suspend fun savePreset(preset: TimerPresetEntity): Long = timerDao.upsertPreset(preset)

    suspend fun deletePreset(preset: TimerPresetEntity) = timerDao.deletePreset(preset)
}
