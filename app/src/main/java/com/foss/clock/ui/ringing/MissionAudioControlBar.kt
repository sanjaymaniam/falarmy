package com.foss.clock.ui.ringing

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeDown
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.foss.clock.domain.alarm.MissionAudioMode
import com.foss.clock.domain.alarm.MissionAudioState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import com.foss.clock.ui.theme.DestructiveRed
import com.foss.clock.ui.theme.FalarmyMotion
import com.foss.clock.ui.theme.frostedGlass
import com.foss.clock.ui.theme.snappyPressScale

/**
 * Compact pill button in the mission header for the optional 10-second focus mute.
 * Displays remaining mute countdown, cooldown timer, or remaining uses (dot indicators).
 */
@Composable
fun MissionMutePill(
    state: MissionAudioState,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.muteButtonEnabled) return

    val clickable = state.isMuted || state.canMute
    val containerColor by animateColorAsState(
        targetValue = when {
            state.isMuted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
            state.canMute -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = tween(180),
        label = "mute_pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            state.isMuted -> MaterialTheme.colorScheme.primary
            state.canMute -> MaterialTheme.colorScheme.outlineVariant
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        },
        animationSpec = tween(180),
        label = "mute_pill_border"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            state.isMuted -> MaterialTheme.colorScheme.primary
            state.canMute -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(180),
        label = "mute_pill_content"
    )

    val label = when {
        state.isMuted -> "Muted ${state.muteRemainingSeconds}s"
        state.cooldownRemainingMs > 0L -> "Wait ${state.cooldownRemainingSeconds}s"
        state.mutesRemaining <= 0 -> "0 mutes left"
        else -> "Mute 10s"
    }

    val icon = when {
        state.isMuted || state.canMute -> Icons.AutoMirrored.Outlined.VolumeOff
        else -> Icons.AutoMirrored.Outlined.VolumeUp
    }

    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .snappyPressScale(interactionSource, pressedScale = 0.92f)
            .frostedGlass(
                shape = CircleShape,
                fillAlpha = if (state.isMuted) 0.72f else 0.52f,
                shadowElevation = 0.dp,
                accentTint = if (state.isMuted) MaterialTheme.colorScheme.primaryContainer else null
            )
            .alpha(if (clickable) 1f else 0.7f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = clickable,
                role = Role.Button,
                onClick = onToggleMute
            )
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.SemiBold,
            color = contentColor
        )
        if (!state.isMuted && state.cooldownRemainingMs <= 0L && state.maxMutes > 0 && state.mutesRemaining > 0) {
            Spacer(modifier = Modifier.width(2.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(state.maxMutes) { index ->
                    val available = index < state.mutesRemaining
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                if (available) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                    )
                }
            }
        }
    }
}

/**
 * Slim status banner showing live audio state during a mission:
 * - Countdown progress bar during a 10-second mute
 * - Calm lowered-volume indicator while actively solving
 * - Full-volume warning when idle escalation triggers
 */
@Composable
fun MissionAudioStatusBanner(
    state: MissionAudioState,
    modifier: Modifier = Modifier
) {
    val showBanner = state.isMuted || state.lowerVolumeEnabled
    if (!showBanner) return

    val isFocusDucked = !state.isMuted && state.mode == MissionAudioMode.FOCUS_DUCKED
    val isEscalated = !state.isMuted &&
        (state.mode == MissionAudioMode.ESCALATING || state.escalatedFromIdle)
    val showCountdown = state.isMuted || isFocusDucked

    val containerColor by animateColorAsState(
        targetValue = when {
            state.isMuted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            isEscalated -> DestructiveRed.copy(alpha = 0.14f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = tween(200),
        label = "audio_banner_bg"
    )
    val accentColor by animateColorAsState(
        targetValue = when {
            state.isMuted -> MaterialTheme.colorScheme.primary
            isEscalated -> DestructiveRed
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(200),
        label = "audio_banner_accent"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            state.isMuted -> MaterialTheme.colorScheme.onSurface
            isEscalated -> DestructiveRed
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(200),
        label = "audio_banner_text"
    )

    val bannerProgress by animateFloatAsState(
        targetValue = when {
            state.isMuted -> state.muteProgress
            isFocusDucked -> state.focusProgress
            else -> 0f
        },
        animationSpec = tween(120),
        label = "audio_banner_progress"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = when {
                        state.isMuted -> Icons.AutoMirrored.Outlined.VolumeOff
                        isFocusDucked -> Icons.AutoMirrored.Outlined.VolumeDown
                        else -> Icons.AutoMirrored.Outlined.VolumeUp
                    },
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = when {
                        state.isMuted -> "Muted to help you focus"
                        isEscalated -> "Full volume - tap screen to lower"
                        isFocusDucked -> "Volume low - tap screen to keep down"
                        else -> "Tap screen to keep volume low"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = textColor
                )
            }

            if (showCountdown) {
                val secondsLeft = if (state.isMuted) {
                    state.muteRemainingSeconds
                } else {
                    state.focusRemainingSeconds
                }
                Text(
                    text = "${secondsLeft}s",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor
                )
            }
        }

        if (showCountdown) {
            LinearProgressIndicator(
                progress = { bannerProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                strokeCap = StrokeCap.Round
            )
        }
    }
}
