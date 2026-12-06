package com.foss.clock.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Direct-Boot-aware receiver that reschedules enabled alarms and restores
 * interrupted ringing alarms on LOCKED_BOOT_COMPLETED, BOOT_COMPLETED,
 * TIME_SET, and TIMEZONE_CHANGED (Phase 1).
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        // TODO(Phase 1): Reschedule alarms from Device Protected Storage DB.
    }
}
