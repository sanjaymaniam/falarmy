package com.foss.clock.service

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Foreground service driving active countdowns, Android 16 Live Update progress
 * notifications, and the optional floating Mini-Timer overlay (Phase 4 & 5).
 */
class TimerForegroundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // TODO(Phase 4): Implement countdown ticker and foreground notification.
        return START_STICKY
    }
}
