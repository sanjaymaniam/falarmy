package com.foss.clock.app

import android.content.Context
import com.foss.clock.data.backup.BackupManager
import com.foss.clock.data.db.ClockDatabase
import com.foss.clock.data.prefs.UserPreferences
import com.foss.clock.domain.alarm.AlarmScheduler
import com.foss.clock.domain.alarm.AlarmSchedulerImpl
import com.foss.clock.domain.timer.PresetManager
import com.foss.clock.ui.theme.PixelHaptics

/**
 * Lightweight manual dependency container (no reflection / DI framework overhead).
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val deviceProtectedContext: Context = context.deviceProtectedContext()

    val database: ClockDatabase by lazy {
        ClockDatabase.create(deviceProtectedContext)
    }

    val userPreferences: UserPreferences by lazy {
        UserPreferences(deviceProtectedContext)
    }

    val alarmScheduler: AlarmScheduler by lazy {
        AlarmSchedulerImpl(appContext)
    }

    val haptics: PixelHaptics by lazy {
        PixelHaptics(appContext)
    }

    val presetManager: PresetManager by lazy {
        PresetManager(database.timerDao())
    }

    val backupManager: BackupManager by lazy {
        BackupManager(database, userPreferences, alarmScheduler)
    }
}
