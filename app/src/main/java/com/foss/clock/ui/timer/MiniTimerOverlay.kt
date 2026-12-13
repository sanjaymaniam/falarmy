package com.foss.clock.ui.timer

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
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
 * Compact, draggable, edge-snapping floating Mini-Timer pill rendered via
 * [WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY] when the app is backgrounded.
 */
class MiniTimerOverlay(
    private val context: Context,
    private val onTogglePauseResume: (timerId: Long, isRunning: Boolean) -> Unit,
    private val onClose: () -> Unit
) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private var rootView: LinearLayout? = null
    private var ringView: MiniRingView? = null
    private var timeView: TextView? = null
    private var toggleButton: ImageView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var currentTimerId: Long = -1L
    private var currentIsRunning: Boolean = false

    fun showOrUpdate(
        timerId: Long,
        remainingMillis: Long,
        totalDurationMillis: Long,
        isRunning: Boolean
    ) {
        if (!Settings.canDrawOverlays(context)) {
            dismiss()
            return
        }

        currentTimerId = timerId
        currentIsRunning = isRunning

        if (rootView == null) {
            createAndAttachView()
        }

        val progress = if (totalDurationMillis > 0L) {
            (remainingMillis.toFloat() / totalDurationMillis.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        ringView?.setProgress(progress)
        timeView?.text = TimerEngine.formatDuration(remainingMillis)
        toggleButton?.setImageResource(if (isRunning) R.drawable.ic_pause else R.drawable.ic_play)
    }

    fun dismiss() {
        rootView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        rootView = null
        ringView = null
        timeView = null
        toggleButton = null
        layoutParams = null
    }

    private fun createAndAttachView() {
        val density = context.resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val pillBackground = GradientDrawable().apply {
            setColor(Color.parseColor("#EE161618"))
            cornerRadius = dp(28).toFloat()
            setStroke(dp(1), Color.parseColor("#40C49BFF"))
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pillBackground
            setPadding(dp(12), dp(8), dp(12), dp(8))
            elevation = dp(8).toFloat()
        }

        val ring = MiniRingView(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply {
                marginEnd = dp(8)
            }
        }

        val timeText = TextView(context).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            fontFeatureSettings = "tnum"
            setPadding(0, 0, dp(10), 0)
        }

        val pauseResumeBtn = ImageView(context).apply {
            setImageResource(R.drawable.ic_pause)
            contentDescription = "Pause or resume timer"
            setPadding(dp(6), dp(2), dp(6), dp(2))
            setOnClickListener {
                if (currentTimerId != -1L) {
                    onTogglePauseResume(currentTimerId, currentIsRunning)
                }
            }
        }

        val closeBtn = ImageView(context).apply {
            setImageResource(R.drawable.ic_close)
            contentDescription = "Close mini timer"
            setPadding(dp(6), dp(2), dp(2), dp(2))
            setOnClickListener {
                dismiss()
                onClose()
            }
        }

        container.addView(ring)
        container.addView(timeText)
        container.addView(pauseResumeBtn)
        container.addView(closeBtn)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(16)
            y = dp(120)
        }

        attachDragAndTapListener(container, params)

        windowManager.addView(container, params)
        rootView = container
        ringView = ring
        timeView = timeText
        toggleButton = pauseResumeBtn
        layoutParams = params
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
                            putExtra(MainActivity.EXTRA_INITIAL_TAB, 1)
                        }
                        context.startActivity(openApp)
                    } else {
                        // Snap to left or right screen edge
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

    private class MiniRingView(context: Context) : View(context) {
        private var progress = 1f
        private val rect = RectF()
        private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = Color.parseColor("#3A3A40")
        }
        private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
            color = Color.parseColor("#C49BFF")
        }

        fun setProgress(value: Float) {
            progress = value.coerceIn(0f, 1f)
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val pad = 4f
            rect.set(pad, pad, width - pad, height - pad)
            canvas.drawArc(rect, -90f, 360f, false, trackPaint)
            canvas.drawArc(rect, -90f, 360f * progress, false, arcPaint)
        }
    }
}
