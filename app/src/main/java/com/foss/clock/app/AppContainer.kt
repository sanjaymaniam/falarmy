package com.foss.clock.app

import android.content.Context
import com.foss.clock.data.db.ClockDatabase
import com.foss.clock.data.prefs.UserPreferences

/**
 * Lightweight manual dependency container (no reflection / DI framework overhead).
 */
class AppContainer(context: Context) {
    val deviceProtectedContext: Context = context.deviceProtectedContext()

    val database: ClockDatabase by lazy {
        ClockDatabase.create(deviceProtectedContext)
    }

    val userPreferences: UserPreferences by lazy {
        UserPreferences(deviceProtectedContext)
    }
}
