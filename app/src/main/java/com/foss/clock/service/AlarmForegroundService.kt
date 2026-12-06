package com.foss.clock.service

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Foreground service managing alarm audio (USAGE_ALARM), gradual volume ramp,
 * vibration, wake lock, and full-screen intent notification (Phase 1).
 */
class AlarmForegroundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // TODO(Phase 1): Implement foreground notification, audio engine, and volume ramp.
        return START_STICKY
    }
}
