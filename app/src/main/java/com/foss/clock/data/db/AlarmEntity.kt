package com.foss.clock.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int, // 0..23
    val minute: Int, // 0..59
    val repeatDaysBitmask: Int = 0, // 0 = one-time; bits 0..6 = Mon..Sun
    val isEnabled: Boolean = true,
    val skipNextOccurrence: Boolean = false,
    val label: String = "",
    val ringtoneUri: String? = null, // null = default system alarm
    val volumePercent: Int = 85, // 10..100
    val gradualRampSeconds: Int = 30,
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 5,
    val maxSnoozeCount: Int = 0, // 0 = disabled
    val wakeUpCheckMinutes: Int? = null, // null = disabled
    val speakTimeIntervalSeconds: Int = 0, // 0 = disabled
    val missionsJson: String = "[]", // Serialized List<MissionConfig>
    val coverPhotoPath: String? = null, // Device-protected path to JPEG cover photo
    val customMessage: String = "", // Optional message shown on ringing screen
    val lowerVolumeOnTouch: Boolean = false, // Keep volume low while screen is touched every 15s
    val lowerVolumeOnTouchPercent: Int = 0 // Target volume % (0..100) while active on mission screen
)
