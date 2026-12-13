package com.foss.clock

import com.foss.clock.domain.alarm.PreflightStatus
import com.foss.clock.service.PowerMenuGuardController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PowerMenuGuardControllerTest {

    private val targetFull = "com.foss.clock/com.foss.clock.service.PowerMenuGuardService"
    private val targetShort = "com.foss.clock/.service.PowerMenuGuardService"
    private val otherService = "com.google.android.marvin.talkback/.TalkBackService"

    @Test
    fun updateEnabledServicesList_addsWhenEmptyOrNull() {
        assertEquals(
            targetFull,
            PowerMenuGuardController.updateEnabledServicesList(
                currentServices = null,
                targetComponent = targetFull,
                targetShortComponent = targetShort,
                enable = true
            )
        )
        assertEquals(
            targetFull,
            PowerMenuGuardController.updateEnabledServicesList(
                currentServices = "",
                targetComponent = targetFull,
                targetShortComponent = targetShort,
                enable = true
            )
        )
    }

    @Test
    fun updateEnabledServicesList_preservesOtherServicesWithoutDuplicates() {
        val current = "$otherService:$targetShort"
        assertEquals(
            "$otherService:$targetFull",
            PowerMenuGuardController.updateEnabledServicesList(
                currentServices = current,
                targetComponent = targetFull,
                targetShortComponent = targetShort,
                enable = true
            )
        )
    }

    @Test
    fun updateEnabledServicesList_removesBothFullAndShortNamesWhilePreservingOthers() {
        assertEquals(
            otherService,
            PowerMenuGuardController.updateEnabledServicesList(
                currentServices = "$otherService:$targetFull",
                targetComponent = targetFull,
                targetShortComponent = targetShort,
                enable = false
            )
        )
        assertEquals(
            "",
            PowerMenuGuardController.updateEnabledServicesList(
                currentServices = targetShort,
                targetComponent = targetFull,
                targetShortComponent = targetShort,
                enable = false
            )
        )
    }

    @Test
    fun preflightStatus_readyWhenWriteSecureSettingsGranted() {
        val status = PreflightStatus(
            canUseFullScreenIntent = true,
            hasPostNotifications = true,
            canScheduleExactAlarms = true,
            isIgnoringBatteryOptimizations = true,
            isPowerMenuGuardEnabled = false,
            hasWriteSecureSettings = true
        )
        assertTrue(status.isPowerMenuGuardReady)
        assertTrue(status.allCriticalGranted)

        val notReady = status.copy(hasWriteSecureSettings = false)
        assertFalse(notReady.isPowerMenuGuardReady)
        assertFalse(notReady.allCriticalGranted)
    }
}
