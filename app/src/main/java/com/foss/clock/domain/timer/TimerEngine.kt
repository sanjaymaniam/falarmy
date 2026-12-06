package com.foss.clock.domain.timer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.foss.clock.data.db.ActiveTimerEntity
import com.foss.clock.service.TimerReceiver
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Monotonic elapsedRealtime()-based countdown engine and formatting utilities.
 */
object TimerEngine {

    private val completionFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun computeRemainingMillis(timer: ActiveTimerEntity, elapsedRealtimeNow: Long): Long {
        if (!timer.isRunning) return timer.remainingMillis.coerceAtLeast(0L)
        val end = timer.endElapsedRealtime ?: return timer.remainingMillis.coerceAtLeast(0L)
        return (end - elapsedRealtimeNow).coerceAtLeast(0L)
    }

    fun formatDuration(millis: Long): String {
        val totalSeconds = ((millis + 999L) / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format("%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }

    fun formatFullHms(millis: Long): String {
        val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format("%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatOverrun(overrunMillis: Long): String {
        val totalSeconds = (overrunMillis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format("-%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("-%02d:%02d", minutes, seconds)
        }
    }

    fun formatCompletionClock(
        remainingMillis: Long,
        nowEpochMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val finishInstant = Instant.ofEpochMilli(nowEpochMillis + remainingMillis.coerceAtLeast(0L))
        return completionFormatter.format(finishInstant.atZone(zoneId))
    }

    fun scheduleExactWakeup(context: Context, timerId: Long, endElapsedRealtime: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pi = buildTimerPendingIntent(context, timerId)
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            endElapsedRealtime,
            pi
        )
    }

    fun cancelExactWakeup(context: Context, timerId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pi = buildTimerPendingIntent(context, timerId)
        alarmManager.cancel(pi)
        pi.cancel()
    }

    private fun buildTimerPendingIntent(context: Context, timerId: Long): PendingIntent {
        val intent = Intent(context, TimerReceiver::class.java).apply {
            action = TimerReceiver.ACTION_TIMER_EXPIRED
            putExtra(TimerReceiver.EXTRA_TIMER_ID, timerId)
        }
        return PendingIntent.getBroadcast(
            context,
            TIMER_REQ_OFFSET + timerId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private const val TIMER_REQ_OFFSET = 300_000
}
