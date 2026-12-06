package com.foss.clock.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TimerDao {
    @Query("SELECT * FROM timer_presets ORDER BY sortOrder ASC, id ASC")
    fun observePresets(): Flow<List<TimerPresetEntity>>

    @Upsert
    suspend fun upsertPreset(preset: TimerPresetEntity): Long

    @Delete
    suspend fun deletePreset(preset: TimerPresetEntity)

    @Query("SELECT * FROM active_timers ORDER BY id ASC")
    fun observeActiveTimers(): Flow<List<ActiveTimerEntity>>

    @Query("SELECT * FROM active_timers WHERE id = :id")
    suspend fun getActiveTimer(id: Long): ActiveTimerEntity?

    @Upsert
    suspend fun upsertActiveTimer(timer: ActiveTimerEntity): Long

    @Delete
    suspend fun deleteActiveTimer(timer: ActiveTimerEntity)
}
