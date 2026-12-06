package com.foss.clock.app

import android.content.Context

/**
 * Returns a Device Protected Storage context so alarms, presets, and active ringing
 * state remain readable during Direct Boot (before first unlock after an overnight reboot).
 */
fun Context.deviceProtectedContext(): Context =
    if (isDeviceProtectedStorage) this else createDeviceProtectedStorageContext()
