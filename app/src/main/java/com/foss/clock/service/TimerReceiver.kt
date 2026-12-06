package com.foss.clock.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager

/**
 * Receives exact ELAPSED_REALTIME_WAKEUP intents when a countdown timer expires.
 */
class TimerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_TIMER_EXPIRED) return
        val timerId = intent.getLongExtra(EXTRA_TIMER_ID, -1L)
        if (timerId == -1L) return

        val powerManager = context.getSystemService(PowerManager::class.java)
        val wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Falarmy:TimerReceiver"
        )
        wakeLock.acquire(15_000L)

        val serviceIntent = Intent(context, TimerForegroundService::class.java).apply {
            action = TimerForegroundService.ACTION_TIMER_EXPIRED
            putExtra(EXTRA_TIMER_ID, timerId)
        }
        context.startForegroundService(serviceIntent)
    }

    companion object {
        const val ACTION_TIMER_EXPIRED = "com.foss.clock.ACTION_TIMER_EXPIRED"
        const val EXTRA_TIMER_ID = "extra_timer_id"
    }
}
