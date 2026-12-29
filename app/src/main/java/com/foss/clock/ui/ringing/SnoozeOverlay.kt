package com.foss.clock.ui.ringing

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.foss.clock.MainActivity
import com.foss.clock.R
import com.foss.clock.domain.timer.TimerEngine
import kotlin.math.abs

/**
 * Compact, draggable, edge-snapping floating pill rendered via
 * [WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY] while an alarm is snoozed.
 * Intentionally provides no dismiss or cancel action so snoozing cannot be used
 * to bypass an active alarm.
 */
class SnoozeOverlay(
    private val context: Context
) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private var rootView: LinearLayout? = null
    private var labelView: TextView? = null
    private var countdownView: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    fun showOrUpdate(
        remainingMillis: Long,
        snoozeCount: Int,
        maxSnoozeCount: Int
    ) {
        if (!Settings.canDrawOverlays(context)) {
            dismiss()
            return
        }

        if (rootView == null) {
            createAndAttachView()
        }

        val clampedRemaining = remainingMillis.coerceAtLeast(0L)
        labelView?.text = if (maxSnoozeCount > 0) {
            "Snoozed $snoozeCount/$maxSnoozeCount"
        } else {
            "Snoozed"
        }
        countdownView?.text = TimerEngine.formatDuration(clampedRemaining)
    }

    fun dismiss() {
        rootView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        rootView = null
        labelView = null
        countdownView = null
        layoutParams = null
    }

    private fun createAndAttachView() {
        val density = context.resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val pillBackground = GradientDrawable().apply {
            setColor(Color.parseColor("#DC1C1910"))
            cornerRadius = dp(28).toFloat()
            setStroke(dp(1), Color.parseColor("#66E5B567"))
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pillBackground
            setPadding(dp(12), dp(8), dp(14), dp(8))
            elevation = dp(10).toFloat()
        }

        val iconView = ImageView(context).apply {
            setImageResource(R.drawable.ic_alarm)
            setColorFilter(Color.parseColor("#E5B567"))
            contentDescription = "Alarm snoozed"
            layoutParams = LinearLayout.LayoutParams(dp(18), dp(18)).apply {
                marginEnd = dp(8)
            }
        }

        val labelText = TextView(context).apply {
            setTextColor(Color.parseColor("#E6E1D3"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(0, 0, dp(8), 0)
        }

        val timeText = TextView(context).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            fontFeatureSettings = "tnum"
        }

        container.addView(iconView)
        container.addView(labelText)
        container.addView(timeText)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(16)
            y = dp(72)
        }

        attachDragAndTapListener(container, params)

        runCatching {
            windowManager.addView(container, params)
            rootView = container
            labelView = labelText
            countdownView = timeText
            layoutParams = params
        }
    }

    private fun attachDragAndTapListener(view: View, params: WindowManager.LayoutParams) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > 8 || abs(dy) > 8) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    runCatching { windowManager.updateViewLayout(view, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        val openApp = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            putExtra(MainActivity.EXTRA_INITIAL_TAB, 0)
                        }
                        context.startActivity(openApp)
                    } else {
                        val screenWidth = context.resources.displayMetrics.widthPixels
                        val margin = (12 * context.resources.displayMetrics.density).toInt()
                        val center = params.x + (view.width / 2)
                        params.x = if (center < screenWidth / 2) {
                            margin
                        } else {
                            (screenWidth - view.width - margin).coerceAtLeast(margin)
                        }
                        runCatching { windowManager.updateViewLayout(view, params) }
                    }
                    true
                }
                else -> false
            }
        }
    }
}
