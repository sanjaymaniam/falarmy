package com.foss.clock

import com.foss.clock.domain.alarm.MissionAudioController
import com.foss.clock.domain.alarm.MissionAudioMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MissionAudioControllerTest {

    @Test
    fun initialState_isFullVolumeAndCannotMuteBeforeMission() {
        val controller = MissionAudioController()
        val state = controller.state

        assertEquals(MissionAudioMode.FULL_VOLUME, state.mode)
        assertEquals(1.0f, state.volumeMultiplier, 0.001f)
        assertFalse(state.inMission)
        assertFalse(state.canMute)
        assertEquals(3, state.mutesRemaining)
    }

    @Test
    fun missionInteraction_lowersVolumeToFocusLevelAndAllowsMute() {
        val controller = MissionAudioController()

        val state = controller.onMissionInteraction(nowMs = 1_000L)

        assertTrue(state.inMission)
        assertEquals(MissionAudioMode.FOCUS_DUCKED, state.mode)
        assertEquals(0.30f, state.volumeMultiplier, 0.001f)
        assertEquals(15, state.focusRemainingSeconds)
        assertEquals(1.0f, state.focusProgress, 0.001f)
        assertFalse(state.escalatedFromIdle)
        assertTrue(state.canMute)
    }

    @Test
    fun inactivity_escalatesSmoothlyBackToFullVolumeAndInteractionRecovers() {
        val controller = MissionAudioController()
        controller.onMissionInteraction(nowMs = 1_000L)

        // Halfway through 15s focus window
        val midDucked = controller.tick(nowMs = 8_500L)
        assertEquals(MissionAudioMode.FOCUS_DUCKED, midDucked.mode)
        assertEquals(8, midDucked.focusRemainingSeconds)
        assertEquals(0.5f, midDucked.focusProgress, 0.01f)

        // Still within 15s focus window
        val stillDucked = controller.tick(nowMs = 15_999L)
        assertEquals(MissionAudioMode.FOCUS_DUCKED, stillDucked.mode)
        assertEquals(0.30f, stillDucked.volumeMultiplier, 0.001f)

        // Midpoint of 3s escalation ramp (16.5s idle => 50% of ramp)
        val escalating = controller.tick(nowMs = 17_500L)
        assertEquals(MissionAudioMode.ESCALATING, escalating.mode)
        assertEquals(0.65f, escalating.volumeMultiplier, 0.01f)
        assertEquals(0, escalating.focusRemainingSeconds)
        assertEquals(0.0f, escalating.focusProgress, 0.001f)
        assertTrue(escalating.escalatedFromIdle)

        // Past 15s + 3s => full volume
        val full = controller.tick(nowMs = 19_000L)
        assertEquals(MissionAudioMode.FULL_VOLUME, full.mode)
        assertEquals(1.0f, full.volumeMultiplier, 0.001f)
        assertTrue(full.escalatedFromIdle)

        // User interacts again => immediately lowers back to focus volume
        val recovered = controller.onMissionInteraction(nowMs = 20_000L)
        assertEquals(MissionAudioMode.FOCUS_DUCKED, recovered.mode)
        assertEquals(0.30f, recovered.volumeMultiplier, 0.001f)
        assertFalse(recovered.escalatedFromIdle)
    }

    @Test
    fun muteWithoutInteraction_snapsBackToFullVolumeAndEnforcesCooldown() {
        val controller = MissionAudioController()
        controller.onMissionInteraction(nowMs = 0L)

        val muted = controller.requestMute(nowMs = 1_000L)
        assertEquals(MissionAudioMode.MUTED, muted.mode)
        assertEquals(0.0f, muted.volumeMultiplier, 0.001f)
        assertEquals(10, muted.muteRemainingSeconds)
        assertEquals(1.0f, muted.muteProgress, 0.001f)
        assertEquals(2, muted.mutesRemaining)
        assertFalse(muted.canMute)

        val midMute = controller.tick(nowMs = 6_000L)
        assertTrue(midMute.isMuted)
        assertEquals(5, midMute.muteRemainingSeconds)
        assertEquals(0.5f, midMute.muteProgress, 0.01f)

        // Mute expires at 11_000L with ZERO interactions during mute => anti-sleep full volume
        val expired = controller.tick(nowMs = 11_000L)
        assertEquals(MissionAudioMode.FULL_VOLUME, expired.mode)
        assertEquals(1.0f, expired.volumeMultiplier, 0.001f)
        assertTrue(expired.escalatedFromIdle)
        assertEquals(20, expired.cooldownRemainingSeconds)
        assertFalse(expired.canMute)

        // Attempt to spam mute during cooldown is rejected
        val blockedMute = controller.requestMute(nowMs = 20_000L)
        assertFalse(blockedMute.isMuted)
        assertEquals(2, blockedMute.mutesRemaining)

        // Cooldown expires at 31_000L => mute allowed again
        val afterCooldown = controller.tick(nowMs = 31_000L)
        assertEquals(0, afterCooldown.cooldownRemainingSeconds)
        assertTrue(afterCooldown.canMute)
    }

    @Test
    fun muteWithActiveInteraction_resumesAtFocusVolumeAfterTenSeconds() {
        val controller = MissionAudioController()
        controller.onMissionInteraction(nowMs = 0L)
        controller.requestMute(nowMs = 1_000L)

        // User actively solves during mute
        val duringMute = controller.onMissionInteraction(nowMs = 5_000L)
        assertTrue(duringMute.isMuted)

        // Mute expires at 11_000L => gently resumes at focus volume because user stayed active
        val resumed = controller.tick(nowMs = 11_000L)
        assertEquals(MissionAudioMode.FOCUS_DUCKED, resumed.mode)
        assertEquals(0.30f, resumed.volumeMultiplier, 0.001f)
        assertFalse(resumed.escalatedFromIdle)
        assertEquals(20, resumed.cooldownRemainingSeconds)

        // If user then goes idle after last interaction (5_000L + 15_000L = 20_000L), it still escalates
        val laterIdle = controller.tick(nowMs = 23_000L)
        assertEquals(MissionAudioMode.FULL_VOLUME, laterIdle.mode)
        assertTrue(laterIdle.escalatedFromIdle)
    }

    @Test
    fun maxMutesCap_preventsMutingForever() {
        val controller = MissionAudioController()
        controller.onMissionInteraction(nowMs = 0L)

        var now = 1_000L
        repeat(3) {
            val muted = controller.requestMute(nowMs = now)
            assertTrue(muted.isMuted)
            // Advance past 10s mute + 20s cooldown
            now += 30_000L
            controller.tick(nowMs = now)
        }

        val exhausted = controller.state
        assertEquals(0, exhausted.mutesRemaining)
        assertFalse(exhausted.canMute)

        val fourthAttempt = controller.requestMute(nowMs = now + 5_000L)
        assertFalse(fourthAttempt.isMuted)
        assertEquals(3, fourthAttempt.mutesUsed)
    }

    @Test
    fun toggleMuteEarly_cancelsMuteAndStartsCooldown() {
        val controller = MissionAudioController()
        controller.onMissionInteraction(nowMs = 0L)
        controller.toggleMute(nowMs = 1_000L)
        assertTrue(controller.state.isMuted)

        val unmuted = controller.toggleMute(nowMs = 4_000L)
        assertFalse(unmuted.isMuted)
        assertEquals(MissionAudioMode.FOCUS_DUCKED, unmuted.mode)
        assertEquals(20, unmuted.cooldownRemainingSeconds)
        assertFalse(unmuted.canMute)
    }

    @Test
    fun configurationFlags_controlDuckingAndMuteAvailability() {
        val controller = MissionAudioController()
        controller.configure(lowerVolumeEnabled = false, muteButtonEnabled = false)

        val interacted = controller.onMissionInteraction(nowMs = 1_000L)
        assertEquals(MissionAudioMode.FULL_VOLUME, interacted.mode)
        assertEquals(1.0f, interacted.volumeMultiplier, 0.001f)
        assertEquals(0, interacted.focusRemainingSeconds)
        assertFalse(interacted.canMute)

        val muteAttempt = controller.requestMute(nowMs = 2_000L)
        assertFalse(muteAttempt.isMuted)

        // Enabling only mute button allows 10s mute, and resumes at full volume afterwards
        controller.configure(lowerVolumeEnabled = false, muteButtonEnabled = true)
        val muted = controller.requestMute(nowMs = 3_000L)
        assertTrue(muted.isMuted)
        controller.onMissionInteraction(nowMs = 5_000L)

        val afterMute = controller.tick(nowMs = 13_000L)
        assertEquals(MissionAudioMode.FULL_VOLUME, afterMute.mode)
        assertEquals(1.0f, afterMute.volumeMultiplier, 0.001f)
    }

    @Test
    fun reset_restoresInitialStateAndMuteAllowance() {
        val controller = MissionAudioController()
        controller.onMissionInteraction(nowMs = 0L)
        controller.requestMute(nowMs = 1_000L)

        val reset = controller.reset()
        assertEquals(MissionAudioMode.FULL_VOLUME, reset.mode)
        assertEquals(1.0f, reset.volumeMultiplier, 0.001f)
        assertEquals(0, reset.mutesUsed)
        assertEquals(3, reset.mutesRemaining)
        assertFalse(reset.inMission)
    }

    @Test
    fun configureFocusVolumeMultiplier_supportsZeroToHundredPercent() {
        val controller = MissionAudioController()
        controller.configure(
            lowerVolumeEnabled = true,
            muteButtonEnabled = false,
            focusVolumeMultiplier = 0.0f
        )

        val mutedOnTouch = controller.onMissionInteraction(nowMs = 1_000L)
        assertEquals(MissionAudioMode.FOCUS_DUCKED, mutedOnTouch.mode)
        assertEquals(0.0f, mutedOnTouch.volumeMultiplier, 0.001f)
        assertFalse(mutedOnTouch.canMute)

        // Updating multiplier while actively ducked updates target volume immediately
        val updatedHalf = controller.configure(
            lowerVolumeEnabled = true,
            muteButtonEnabled = false,
            focusVolumeMultiplier = 0.5f
        )
        assertEquals(0.5f, updatedHalf.volumeMultiplier, 0.001f)

        // Escalation from 0% ramps cleanly up to 100%
        controller.configure(
            lowerVolumeEnabled = true,
            muteButtonEnabled = false,
            focusVolumeMultiplier = 0.0f
        )
        val midRamp = controller.tick(nowMs = 17_500L)
        assertEquals(MissionAudioMode.ESCALATING, midRamp.mode)
        assertEquals(0.5f, midRamp.volumeMultiplier, 0.01f)
    }
}
