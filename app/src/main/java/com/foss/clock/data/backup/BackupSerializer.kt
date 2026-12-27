package com.foss.clock.data.backup

import com.foss.clock.data.db.AlarmEntity
import com.foss.clock.data.db.ClockDatabase
import com.foss.clock.data.db.TimerPresetEntity
import com.foss.clock.data.prefs.UserPreferences
import com.foss.clock.domain.alarm.AlarmScheduler
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupAlarm(
    val hour: Int,
    val minute: Int,
    val repeatDaysBitmask: Int = 0,
    val isEnabled: Boolean = true,
    val skipNextOccurrence: Boolean = false,
    val label: String = "",
    val ringtoneUri: String? = null,
    val volumePercent: Int = 85,
    val gradualRampSeconds: Int = 30,
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 5,
    val maxSnoozeCount: Int = 0,
    val wakeUpCheckMinutes: Int? = null,
    val speakTimeIntervalSeconds: Int = 0,
    val missionsJson: String = "[]",
    val coverPhotoPath: String? = null,
    val customMessage: String = "",
    val lowerVolumeOnTouch: Boolean = false,
    val lowerVolumeOnTouchPercent: Int = 0
)

@Serializable
data class BackupPreset(
    val label: String = "",
    val durationMillis: Long,
    val sortOrder: Int = 0
)

@Serializable
data class BackupPrefs(
    val useDynamicColor: Boolean = false,
    val forceSpeakerForAlarms: Boolean = true,
    val showMiniTimer: Boolean = true,
    val autoStartPresets: Boolean = true
)

@Serializable
data class FalarmyBackup(
    val version: Int = 1,
    val alarms: List<BackupAlarm> = emptyList(),
    val presets: List<BackupPreset> = emptyList(),
    val prefs: BackupPrefs = BackupPrefs()
)

object BackupSerializer {
    val json: Json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(backup: FalarmyBackup): String = json.encodeToString(backup)

    fun decode(rawJson: String): FalarmyBackup = json.decodeFromString(rawJson)
}

class BackupManager(
    private val database: ClockDatabase,
    private val preferences: UserPreferences,
    private val alarmScheduler: AlarmScheduler
) {
    suspend fun exportJson(): String {
        val alarms = database.alarmDao().observeAll().first().map { a ->
            BackupAlarm(
                hour = a.hour,
                minute = a.minute,
                repeatDaysBitmask = a.repeatDaysBitmask,
                isEnabled = a.isEnabled,
                skipNextOccurrence = a.skipNextOccurrence,
                label = a.label,
                ringtoneUri = a.ringtoneUri,
                volumePercent = a.volumePercent,
                gradualRampSeconds = a.gradualRampSeconds,
                vibrate = a.vibrate,
                snoozeMinutes = a.snoozeMinutes,
                maxSnoozeCount = a.maxSnoozeCount,
                wakeUpCheckMinutes = a.wakeUpCheckMinutes,
                speakTimeIntervalSeconds = a.speakTimeIntervalSeconds,
                missionsJson = a.missionsJson,
                coverPhotoPath = a.coverPhotoPath,
                customMessage = a.customMessage,
                lowerVolumeOnTouch = a.lowerVolumeOnTouch,
                lowerVolumeOnTouchPercent = a.lowerVolumeOnTouchPercent
            )
        }
        val presets = database.timerDao().observePresets().first().map { p ->
            BackupPreset(
                label = p.label,
                durationMillis = p.durationMillis,
                sortOrder = p.sortOrder
            )
        }
        val prefs = BackupPrefs(
            useDynamicColor = preferences.useDynamicColor.first(),
            forceSpeakerForAlarms = preferences.forceSpeakerForAlarms.first(),
            showMiniTimer = preferences.showMiniTimer.first(),
            autoStartPresets = preferences.autoStartPresets.first()
        )
        return BackupSerializer.encode(FalarmyBackup(alarms = alarms, presets = presets, prefs = prefs))
    }

    suspend fun importJson(rawJson: String): Int {
        val backup = BackupSerializer.decode(rawJson)
        val alarmDao = database.alarmDao()
        val timerDao = database.timerDao()

        val importedAlarms = mutableListOf<AlarmEntity>()
        backup.alarms.forEach { b ->
            val entity = AlarmEntity(
                hour = b.hour.coerceIn(0, 23),
                minute = b.minute.coerceIn(0, 59),
                repeatDaysBitmask = b.repeatDaysBitmask,
                isEnabled = b.isEnabled,
                skipNextOccurrence = b.skipNextOccurrence,
                label = b.label,
                ringtoneUri = b.ringtoneUri,
                volumePercent = b.volumePercent.coerceIn(10, 100),
                gradualRampSeconds = b.gradualRampSeconds.coerceIn(0, 300),
                vibrate = b.vibrate,
                snoozeMinutes = b.snoozeMinutes.coerceIn(1, 30),
                maxSnoozeCount = b.maxSnoozeCount.coerceIn(0, 5),
                wakeUpCheckMinutes = b.wakeUpCheckMinutes,
                speakTimeIntervalSeconds = b.speakTimeIntervalSeconds.coerceAtLeast(0),
                missionsJson = b.missionsJson,
                coverPhotoPath = b.coverPhotoPath,
                customMessage = b.customMessage,
                lowerVolumeOnTouch = b.lowerVolumeOnTouch,
                lowerVolumeOnTouchPercent = b.lowerVolumeOnTouchPercent.coerceIn(0, 100)
            )
            val id = alarmDao.upsert(entity)
            importedAlarms.add(entity.copy(id = id))
        }

        backup.presets.forEach { p ->
            if (p.durationMillis > 0L) {
                timerDao.upsertPreset(
                    TimerPresetEntity(
                        label = p.label,
                        durationMillis = p.durationMillis,
                        sortOrder = p.sortOrder
                    )
                )
            }
        }

        preferences.setUseDynamicColor(backup.prefs.useDynamicColor)
        preferences.setForceSpeakerForAlarms(backup.prefs.forceSpeakerForAlarms)
        preferences.setShowMiniTimer(backup.prefs.showMiniTimer)
        preferences.setAutoStartPresets(backup.prefs.autoStartPresets)

        alarmScheduler.rescheduleAll(importedAlarms)
        return importedAlarms.size
    }
}
