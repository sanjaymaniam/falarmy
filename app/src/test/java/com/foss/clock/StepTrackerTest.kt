package com.foss.clock

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorManager
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StepTrackerTest {

    @Test
    fun isSensorAvailable_reflectsStepDetectorPresence() {
        val noSensorMgr = mockk<SensorManager> {
            every { getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) } returns null
        }
        val noSensorCtx = mockk<Context> {
            every { getSystemService(SensorManager::class.java) } returns noSensorMgr
        }
        assertFalse(StepTrackerNoOpHelper.create(noSensorCtx).isSensorAvailable)

        val stepSensor = mockk<Sensor>()
        val hasSensorMgr = mockk<SensorManager> {
            every { getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) } returns stepSensor
        }
        val hasSensorCtx = mockk<Context> {
            every { getSystemService(SensorManager::class.java) } returns hasSensorMgr
        }
        assertTrue(StepTrackerNoOpHelper.create(hasSensorCtx).isSensorAvailable)
    }

    @Test
    fun startStopAndDebounce_countsOnlyStepsBeyondDebounceFloor() {
        val stepSensor = mockk<Sensor> {
            every { type } returns Sensor.TYPE_STEP_DETECTOR
        }
        val otherSensor = mockk<Sensor> {
            every { type } returns Sensor.TYPE_ACCELEROMETER
        }
        val sensorManager = mockk<SensorManager>(relaxed = true) {
            every { getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) } returns stepSensor
            every { registerListener(any(), stepSensor, SensorManager.SENSOR_DELAY_FASTEST) } returns true
        }
        val context = mockk<Context> {
            every { getSystemService(SensorManager::class.java) } returns sensorManager
        }

        val tracker = StepTrackerNoOpHelper.create(context, debounceMillis = 250L)
        val callbacks = mutableListOf<Int>()

        tracker.start(initialSteps = 2) { callbacks.add(it) }
        tracker.start(initialSteps = 0) { } // Ignored while already registered
        verify(exactly = 1) {
            sensorManager.registerListener(tracker, stepSensor, SensorManager.SENSOR_DELAY_FASTEST)
        }

        val stepEvent = mockk<SensorEvent>().apply { sensor = stepSensor }
        val otherEvent = mockk<SensorEvent>().apply { sensor = otherSensor }

        // Advance past initial 0L baseline -> accepted (step 3)
        ShadowSystemClock.advanceBy(Duration.ofMillis(300))
        tracker.onSensorChanged(stepEvent)
        assertEquals(3, tracker.steps.value)

        // Within 250ms debounce floor -> ignored
        ShadowSystemClock.advanceBy(Duration.ofMillis(100))
        tracker.onSensorChanged(stepEvent)
        assertEquals(3, tracker.steps.value)

        // Wrong sensor or null event -> ignored
        ShadowSystemClock.advanceBy(Duration.ofMillis(300))
        tracker.onSensorChanged(otherEvent)
        tracker.onSensorChanged(null)
        assertEquals(3, tracker.steps.value)

        // Valid step after debounce -> accepted (step 4)
        tracker.onSensorChanged(stepEvent)
        assertEquals(4, tracker.steps.value)
        assertEquals(listOf(3, 4), callbacks)

        tracker.stop()
        verify(exactly = 1) { sensorManager.unregisterListener(tracker) }
    }

    private object StepTrackerNoOpHelper {
        fun create(context: Context, debounceMillis: Long = 250L) =
            com.foss.clock.domain.mission.StepTracker(context, debounceMillis)
    }
}
