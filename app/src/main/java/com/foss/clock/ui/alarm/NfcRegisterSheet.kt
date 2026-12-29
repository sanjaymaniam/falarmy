package com.foss.clock.ui.alarm

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.foss.clock.domain.mission.MissionConfig
import com.foss.clock.domain.mission.NfcMatcher
import com.foss.clock.domain.mission.findActivity
import com.foss.clock.ui.theme.PixelHaptics
import com.foss.clock.ui.theme.frostedGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NfcRegisterSheet(
    initialConfig: MissionConfig.Nfc?,
    haptics: PixelHaptics,
    onDismiss: () -> Unit,
    onSave: (MissionConfig.Nfc) -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val tags = remember {
        mutableStateMapOf<String, String>().apply {
            initialConfig?.allowedTagUids?.forEach { uid ->
                put(uid, initialConfig.tagLabels[uid] ?: "NFC Tag")
            }
        }
    }
    var pendingLabel by remember { mutableStateOf("") }
    var lastScannedUid by remember { mutableStateOf<String?>(null) }

    DisposableEffect(activity) {
        if (activity != null) {
            NfcMatcher.enableReaderMode(activity) { uid ->
                haptics.missionComplete()
                lastScannedUid = uid
                val label = pendingLabel.trim().ifBlank { "Tag ${tags.size + 1}" }
                tags[uid] = label
                pendingLabel = ""
            }
        }
        onDispose {
            if (activity != null) {
                NfcMatcher.disableReaderMode(activity)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Text(
                    text = "Register NFC Tags",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Button(
                    enabled = tags.isNotEmpty(),
                    onClick = {
                        haptics.buttonClick()
                        onSave(
                            MissionConfig.Nfc(
                                allowedTagUids = tags.keys.toList(),
                                tagLabels = tags.toMap()
                            )
                        )
                    }
                ) {
                    Text("Save")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(
                        shape = RoundedCornerShape(20.dp),
                        fillAlpha = 0.54f,
                        shadowElevation = 0.dp
                    )
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Nfc,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.padding(start = 12.dp)) {
                    Text(
                        text = if (NfcMatcher.isNfcAvailable(context)) {
                            "Hold an NFC tag to the back of your phone (screen unlocked)"
                        } else {
                            "NFC hardware unavailable on this device"
                        },
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                    lastScannedUid?.let { uid ->
                        Text(
                            text = "Last scanned: $uid",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            OutlinedTextField(
                value = pendingLabel,
                onValueChange = { pendingLabel = it },
                label = { Text("Label for next tag (e.g. Bathroom Mirror)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            tags.forEach { (uid, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(label, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                        Text(uid, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { tags.remove(uid) }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Remove tag", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_NFC_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("NFC Settings (Require device unlock)")
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
