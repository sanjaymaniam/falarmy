package com.foss.clock.domain.mission

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Low-latency step detector using [Sensor.TYPE_STEP_DETECTOR] at
 * [SensorManager.SENSOR_DELAY_FASTEST] with a 250ms software debounce floor
 * to prevent wrist-shaking exploits.
 */
class StepTracker(
    context: Context,
    private val debounceMillis: Long = 250L
) : SensorEventListener {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val stepDetector: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)

    private val _steps = MutableStateFlow(0)
    val steps: StateFlow<Int> = _steps.asStateFlow()

    private var lastAcceptedStepElapsedMs: Long = 0L
    private var onStepCallback: ((Int) -> Unit)? = null
    private var isRegistered = false

    val isSensorAvailable: Boolean
        get() = stepDetector != null

    fun start(initialSteps: Int = 0, onStep: (Int) -> Unit) {
        if (isRegistered) return
        onStepCallback = onStep
        _steps.value = initialSteps.coerceAtLeast(0)
        lastAcceptedStepElapsedMs = 0L
        stepDetector?.let { sensor ->
            isRegistered = sensorManager.registerListener(
                this,
                sensor,
                SensorManager.SENSOR_DELAY_FASTEST
            )
        }
    }

    fun stop() {
        if (isRegistered) {
            sensorManager.unregisterListener(this)
            isRegistered = false
        }
        onStepCallback = null
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_STEP_DETECTOR) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastAcceptedStepElapsedMs < debounceMillis) return

        lastAcceptedStepElapsedMs = now
        val updated = _steps.value + 1
        _steps.value = updated
        onStepCallback?.invoke(updated)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
