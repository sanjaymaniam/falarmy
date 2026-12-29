package com.foss.clock.ui.ringing

import android.app.KeyguardManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.foss.clock.domain.mission.MissionConfig
import com.foss.clock.domain.mission.NfcMatcher
import com.foss.clock.domain.mission.findActivity
import com.foss.clock.ui.theme.DestructiveRed
import com.foss.clock.ui.theme.FalarmyMotion
import com.foss.clock.ui.theme.PixelHaptics
import kotlinx.coroutines.delay

@Composable
fun NfcMissionScreen(
    config: MissionConfig.Nfc,
    haptics: PixelHaptics,
    onInteraction: () -> Unit,
    onMissionComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val keyguardManager = remember(context) { context.getSystemService(KeyguardManager::class.java) }

    var isLocked by remember { mutableStateOf(keyguardManager.isKeyguardLocked) }
    var wrongTagError by remember { mutableStateOf(false) }

    fun requestUnlock() {
        val act = activity ?: return
        keyguardManager.requestDismissKeyguard(
            act,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    isLocked = false
                }
            }
        )
    }

    LaunchedEffect(Unit) {
        if (isLocked) {
            requestUnlock()
        }
        while (isLocked) {
            delay(400L)
            isLocked = keyguardManager.isKeyguardLocked
        }
    }

    LaunchedEffect(wrongTagError) {
        if (wrongTagError) {
            delay(1_200L)
            wrongTagError = false
        }
    }

    DisposableEffect(activity, isLocked, config) {
        if (activity != null && !isLocked) {
            NfcMatcher.enableReaderMode(activity) { uid ->
                onInteraction()
                if (NfcMatcher.matches(uid, config)) {
                    haptics.missionComplete()
                    NfcMatcher.disableReaderMode(activity)
                    onMissionComplete()
                } else {
                    haptics.error()
                    wrongTagError = true
                }
            }
        }
        onDispose {
            if (activity != null) {
                NfcMatcher.disableReaderMode(activity)
            }
        }
    }

    val ringColor by animateColorAsState(
        targetValue = if (wrongTagError) DestructiveRed else MaterialTheme.colorScheme.primary,
        animationSpec = FalarmyMotion.ColorCrossfadeTween,
        label = "nfc_ring"
    )

    val expectedLabels = remember(config) {
        config.allowedTagUids
            .mapNotNull { config.tagLabels[it] }
            .distinct()
            .joinToString(" or ")
            .ifBlank { "Registered NFC Tag" }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(160.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(3.dp, ringColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isLocked) Icons.Outlined.LockOpen else Icons.Outlined.Nfc,
                contentDescription = null,
                tint = ringColor,
                modifier = Modifier.size(64.dp)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = if (isLocked) "Unlock to Scan NFC Tag" else "Scan NFC Tag",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = if (wrongTagError) {
                "Wrong NFC tag. Expected: $expectedLabels"
            } else if (isLocked) {
                "Pixel requires device unlock before powering on the NFC radio."
            } else {
                "Hold your Pixel against: $expectedLabels"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (wrongTagError) DestructiveRed else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (isLocked) {
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = {
                    onInteraction()
                    requestUnlock()
                },
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(0.7f)
            ) {
                Text("Unlock Phone")
            }
        }
    }
}
