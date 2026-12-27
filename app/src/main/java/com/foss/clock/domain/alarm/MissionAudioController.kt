package com.foss.clock.domain.alarm

enum class MissionAudioMode {
    FULL_VOLUME,
    FOCUS_DUCKED,
    ESCALATING,
    MUTED
}

data class MissionAudioState(
    val mode: MissionAudioMode = MissionAudioMode.FULL_VOLUME,
    val volumeMultiplier: Float = 1.0f,
    val muteRemainingMs: Long = 0L,
    val muteDurationMs: Long = MissionAudioController.DEFAULT_MUTE_DURATION_MS,
    val cooldownRemainingMs: Long = 0L,
    val cooldownDurationMs: Long = MissionAudioController.DEFAULT_COOLDOWN_DURATION_MS,
    val focusRemainingMs: Long = 0L,
    val focusDurationMs: Long = MissionAudioController.DEFAULT_INACTIVITY_TIMEOUT_MS,
    val mutesUsed: Int = 0,
    val maxMutes: Int = MissionAudioController.DEFAULT_MAX_MUTES,
    val lowerVolumeEnabled: Boolean = true,
    val muteButtonEnabled: Boolean = true,
    val inMission: Boolean = false,
    val escalatedFromIdle: Boolean = false
) {
    val isMuted: Boolean get() = mode == MissionAudioMode.MUTED

    val mutesRemaining: Int get() = (maxMutes - mutesUsed).coerceAtLeast(0)

    val canMute: Boolean
        get() = inMission &&
            muteButtonEnabled &&
            !isMuted &&
            cooldownRemainingMs <= 0L &&
            mutesRemaining > 0

    val muteProgress: Float
        get() = if (isMuted && muteDurationMs > 0L) {
            (muteRemainingMs.toFloat() / muteDurationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val muteRemainingSeconds: Int
        get() = if (muteRemainingMs <= 0L) 0 else ((muteRemainingMs + 999L) / 1000L).toInt()

    val cooldownRemainingSeconds: Int
        get() = if (cooldownRemainingMs <= 0L) 0 else ((cooldownRemainingMs + 999L) / 1000L).toInt()

    val focusProgress: Float
        get() = if (mode == MissionAudioMode.FOCUS_DUCKED && focusDurationMs > 0L) {
            (focusRemainingMs.toFloat() / focusDurationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val focusRemainingSeconds: Int
        get() = if (focusRemainingMs <= 0L) 0 else ((focusRemainingMs + 999L) / 1000L).toInt()
}

/**
 * Pure state machine managing alarm volume lowering during active mission solving
 * and an optional 10-second mute with anti-sleep safeguards:
 * - Lowered focus volume (30%) while actively interacting with a mission
 * - Automatic escalation back to 100% if the user goes idle for 15 seconds
 * - Optional 10-second mute capped per alarm with a 20-second cooldown between mutes
 * - If no interaction occurs during a 10-second mute, audio snaps back to 100% full volume
 */
class MissionAudioController(
    private var focusVolumeMultiplier: Float = DEFAULT_FOCUS_VOLUME_MULTIPLIER,
    private val muteDurationMs: Long = DEFAULT_MUTE_DURATION_MS,
    private val cooldownDurationMs: Long = DEFAULT_COOLDOWN_DURATION_MS,
    private val inactivityTimeoutMs: Long = DEFAULT_INACTIVITY_TIMEOUT_MS,
    private val escalationRampMs: Long = DEFAULT_ESCALATION_RAMP_MS,
    private val maxMutes: Int = DEFAULT_MAX_MUTES
) {
    private var lowerVolumeEnabled: Boolean = true
    private var muteButtonEnabled: Boolean = true
    private var inMission: Boolean = false
    private var lastInteractionMs: Long = 0L
    private var muteEndsAtMs: Long = 0L
    private var cooldownEndsAtMs: Long = 0L
    private var mutesUsed: Int = 0
    private var hadInteractionDuringMute: Boolean = false
    private var forceFullVolumeUntilInteraction: Boolean = false

    var state: MissionAudioState = buildIdleState()
        private set

    fun configure(
        lowerVolumeEnabled: Boolean,
        muteButtonEnabled: Boolean,
        focusVolumeMultiplier: Float = this.focusVolumeMultiplier
    ): MissionAudioState {
        this.lowerVolumeEnabled = lowerVolumeEnabled
        this.muteButtonEnabled = muteButtonEnabled
        this.focusVolumeMultiplier = focusVolumeMultiplier.coerceIn(0f, 1f)
        state = state.copy(
            lowerVolumeEnabled = lowerVolumeEnabled,
            muteButtonEnabled = muteButtonEnabled,
            mode = if (!lowerVolumeEnabled && state.mode != MissionAudioMode.MUTED) {
                MissionAudioMode.FULL_VOLUME
            } else {
                state.mode
            },
            volumeMultiplier = when {
                !lowerVolumeEnabled && state.mode != MissionAudioMode.MUTED -> 1.0f
                state.mode == MissionAudioMode.FOCUS_DUCKED -> this.focusVolumeMultiplier
                else -> state.volumeMultiplier
            },
            focusRemainingMs = if (!lowerVolumeEnabled) 0L else state.focusRemainingMs,
            escalatedFromIdle = if (!lowerVolumeEnabled) false else state.escalatedFromIdle
        )
        return state
    }

    fun reset(): MissionAudioState {
        inMission = false
        lastInteractionMs = 0L
        muteEndsAtMs = 0L
        cooldownEndsAtMs = 0L
        mutesUsed = 0
        hadInteractionDuringMute = false
        forceFullVolumeUntilInteraction = false
        state = buildIdleState()
        return state
    }

    fun onMissionInteraction(nowMs: Long): MissionAudioState {
        tick(nowMs)
        inMission = true
        lastInteractionMs = nowMs
        forceFullVolumeUntilInteraction = false

        if (state.isMuted) {
            hadInteractionDuringMute = true
            state = state.copy(inMission = true)
            return state
        }

        val cooldownRemaining = (cooldownEndsAtMs - nowMs).coerceAtLeast(0L)
        state = if (lowerVolumeEnabled) {
            state.copy(
                mode = MissionAudioMode.FOCUS_DUCKED,
                volumeMultiplier = focusVolumeMultiplier,
                cooldownRemainingMs = cooldownRemaining,
                focusRemainingMs = inactivityTimeoutMs,
                inMission = true,
                escalatedFromIdle = false
            )
        } else {
            state.copy(
                mode = MissionAudioMode.FULL_VOLUME,
                volumeMultiplier = 1.0f,
                cooldownRemainingMs = cooldownRemaining,
                focusRemainingMs = 0L,
                inMission = true,
                escalatedFromIdle = false
            )
        }
        return state
    }

    fun requestMute(nowMs: Long): MissionAudioState {
        tick(nowMs)
        if (!state.canMute) return state

        muteEndsAtMs = nowMs + muteDurationMs
        hadInteractionDuringMute = false
        forceFullVolumeUntilInteraction = false
        mutesUsed += 1

        state = state.copy(
            mode = MissionAudioMode.MUTED,
            volumeMultiplier = 0.0f,
            muteRemainingMs = muteDurationMs,
            cooldownRemainingMs = 0L,
            focusRemainingMs = 0L,
            mutesUsed = mutesUsed,
            escalatedFromIdle = false
        )
        return state
    }

    fun cancelMute(nowMs: Long): MissionAudioState {
        if (!state.isMuted) return tick(nowMs)

        muteEndsAtMs = 0L
        cooldownEndsAtMs = nowMs + cooldownDurationMs
        lastInteractionMs = nowMs
        hadInteractionDuringMute = false
        forceFullVolumeUntilInteraction = false

        state = if (lowerVolumeEnabled && inMission) {
            state.copy(
                mode = MissionAudioMode.FOCUS_DUCKED,
                volumeMultiplier = focusVolumeMultiplier,
                muteRemainingMs = 0L,
                cooldownRemainingMs = cooldownDurationMs,
                focusRemainingMs = inactivityTimeoutMs,
                escalatedFromIdle = false
            )
        } else {
            state.copy(
                mode = MissionAudioMode.FULL_VOLUME,
                volumeMultiplier = 1.0f,
                muteRemainingMs = 0L,
                cooldownRemainingMs = cooldownDurationMs,
                focusRemainingMs = 0L,
                escalatedFromIdle = false
            )
        }
        return state
    }

    fun toggleMute(nowMs: Long): MissionAudioState =
        if (state.isMuted) cancelMute(nowMs) else requestMute(nowMs)

    fun tick(nowMs: Long): MissionAudioState {
        if (state.isMuted) {
            val remaining = (muteEndsAtMs - nowMs).coerceAtLeast(0L)
            if (remaining > 0L) {
                state = state.copy(muteRemainingMs = remaining)
                return state
            }

            // 10-second mute expired: enforce cooldown and check whether user stayed active
            cooldownEndsAtMs = muteEndsAtMs + cooldownDurationMs
            muteEndsAtMs = 0L
            val cooldownRemaining = (cooldownEndsAtMs - nowMs).coerceAtLeast(0L)

            if (!hadInteractionDuringMute) {
                // Anti-sleep safeguard: no interaction during mute -> snap to full volume
                forceFullVolumeUntilInteraction = true
                state = state.copy(
                    mode = MissionAudioMode.FULL_VOLUME,
                    volumeMultiplier = 1.0f,
                    muteRemainingMs = 0L,
                    cooldownRemainingMs = cooldownRemaining,
                    focusRemainingMs = 0L,
                    escalatedFromIdle = lowerVolumeEnabled
                )
                return state
            }

            hadInteractionDuringMute = false
            if (!lowerVolumeEnabled) {
                state = state.copy(
                    mode = MissionAudioMode.FULL_VOLUME,
                    volumeMultiplier = 1.0f,
                    muteRemainingMs = 0L,
                    cooldownRemainingMs = cooldownRemaining,
                    focusRemainingMs = 0L,
                    escalatedFromIdle = false
                )
                return state
            }
            // Fall through to compute focus-ducked / escalating state from lastInteractionMs
        }

        val cooldownRemaining = (cooldownEndsAtMs - nowMs).coerceAtLeast(0L)

        if (!inMission || !lowerVolumeEnabled) {
            state = state.copy(
                mode = MissionAudioMode.FULL_VOLUME,
                volumeMultiplier = 1.0f,
                muteRemainingMs = 0L,
                cooldownRemainingMs = cooldownRemaining,
                focusRemainingMs = 0L,
                escalatedFromIdle = false
            )
            return state
        }

        if (forceFullVolumeUntilInteraction) {
            state = state.copy(
                mode = MissionAudioMode.FULL_VOLUME,
                volumeMultiplier = 1.0f,
                muteRemainingMs = 0L,
                cooldownRemainingMs = cooldownRemaining,
                focusRemainingMs = 0L,
                escalatedFromIdle = true
            )
            return state
        }

        val idleMs = (nowMs - lastInteractionMs).coerceAtLeast(0L)
        state = when {
            idleMs < inactivityTimeoutMs -> state.copy(
                mode = MissionAudioMode.FOCUS_DUCKED,
                volumeMultiplier = focusVolumeMultiplier,
                muteRemainingMs = 0L,
                cooldownRemainingMs = cooldownRemaining,
                focusRemainingMs = (inactivityTimeoutMs - idleMs).coerceAtLeast(0L),
                escalatedFromIdle = false
            )
            escalationRampMs > 0L && idleMs < inactivityTimeoutMs + escalationRampMs -> {
                val rampProgress = ((idleMs - inactivityTimeoutMs).toFloat() / escalationRampMs.toFloat())
                    .coerceIn(0f, 1f)
                val multiplier = focusVolumeMultiplier + (1.0f - focusVolumeMultiplier) * rampProgress
                state.copy(
                    mode = MissionAudioMode.ESCALATING,
                    volumeMultiplier = multiplier,
                    muteRemainingMs = 0L,
                    cooldownRemainingMs = cooldownRemaining,
                    focusRemainingMs = 0L,
                    escalatedFromIdle = true
                )
            }
            else -> state.copy(
                mode = MissionAudioMode.FULL_VOLUME,
                volumeMultiplier = 1.0f,
                muteRemainingMs = 0L,
                cooldownRemainingMs = cooldownRemaining,
                focusRemainingMs = 0L,
                escalatedFromIdle = true
            )
        }
        return state
    }

    private fun buildIdleState(): MissionAudioState = MissionAudioState(
        mode = MissionAudioMode.FULL_VOLUME,
        volumeMultiplier = 1.0f,
        muteRemainingMs = 0L,
        muteDurationMs = muteDurationMs,
        cooldownRemainingMs = 0L,
        cooldownDurationMs = cooldownDurationMs,
        focusRemainingMs = 0L,
        focusDurationMs = inactivityTimeoutMs,
        mutesUsed = 0,
        maxMutes = maxMutes,
        lowerVolumeEnabled = lowerVolumeEnabled,
        muteButtonEnabled = muteButtonEnabled,
        inMission = false,
        escalatedFromIdle = false
    )

    companion object {
        const val DEFAULT_FOCUS_VOLUME_MULTIPLIER = 0.30f
        const val DEFAULT_MUTE_DURATION_MS = 10_000L
        const val DEFAULT_COOLDOWN_DURATION_MS = 20_000L
        const val DEFAULT_INACTIVITY_TIMEOUT_MS = 15_000L
        const val DEFAULT_ESCALATION_RAMP_MS = 3_000L
        const val DEFAULT_MAX_MUTES = 3
    }
}
