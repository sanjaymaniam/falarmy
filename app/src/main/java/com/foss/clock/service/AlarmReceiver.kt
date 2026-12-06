package com.foss.clock.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Receives exact alarm intents, acquires a short WakeLock, and hands off
 * immediately to AlarmForegroundService (Phase 1).
 */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        // TODO(Phase 1): Acquire WakeLock and startForegroundService(AlarmForegroundService).
    }
}
