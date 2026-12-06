package com.foss.clock.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "active_timers")
data class ActiveTimerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String = "",
    val totalDurationMillis: Long,
    val remainingMillis: Long,
    val endElapsedRealtime: Long?, // Non-null when running; null when paused
    val isRunning: Boolean
)
