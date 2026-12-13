package com.foss.clock

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foss.clock.app.ClockApplication
import com.foss.clock.domain.alarm.PreflightChecker
import com.foss.clock.service.AlarmForegroundService
import com.foss.clock.service.PowerMenuGuardController
import com.foss.clock.service.TimerForegroundService
import com.foss.clock.ui.alarm.AlarmListScreen
import com.foss.clock.ui.ringing.AlarmActivity
import com.foss.clock.ui.settings.SettingsSheet
import com.foss.clock.ui.theme.AccentPreset
import com.foss.clock.ui.theme.FalarmyTheme
import com.foss.clock.ui.theme.TrueBlack
import com.foss.clock.ui.timer.TimerScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )

        val initialTab = intent?.getIntExtra(EXTRA_INITIAL_TAB, 0) ?: 0
        val userPreferences = (application as ClockApplication).container.userPreferences

        setContent {
            val accentName by userPreferences.accentColorName.collectAsStateWithLifecycle(
                initialValue = "DYNAMIC"
            )
            FalarmyTheme(accentPreset = AccentPreset.fromName(accentName)) {
                FalarmyRoot(initialTab = initialTab)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!AlarmForegroundService.ringingState.value.isRinging) {
            PowerMenuGuardController.disableAfterRinging(this)
        }
        if (AlarmForegroundService.ringingState.value.isRinging ||
            TimerForegroundService.expiredState.value.isExpired
        ) {
            startActivity(
                Intent(this, AlarmActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
            )
        }
    }

    companion object {
        const val EXTRA_INITIAL_TAB = "extra_initial_tab"
    }
}

@Composable
private fun FalarmyRoot(initialTab: Int = 0) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab) }
    var preflightStatus by remember { mutableStateOf(PreflightChecker.check(context)) }
    var showSettings by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        preflightStatus = PreflightChecker.check(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> TimerForegroundService.isAppInForeground = true
                Lifecycle.Event.ON_STOP -> TimerForegroundService.isAppInForeground = false
                Lifecycle.Event.ON_RESUME -> preflightStatus = PreflightChecker.check(context)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = TrueBlack,
        bottomBar = {
            NavigationBar(containerColor = TrueBlack) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {},
                    label = { Text(stringResource(R.string.tab_alarm)) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {},
                    label = { Text(stringResource(R.string.tab_timer)) }
                )
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> AlarmListScreen(
                preflightStatus = preflightStatus,
                onRequestPostNotifications = {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
                onOpenSettings = { showSettings = true },
                modifier = Modifier.padding(innerPadding)
            )
            else -> TimerScreen(
                onOpenSettings = { showSettings = true },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    if (showSettings) {
        SettingsSheet(onDismiss = { showSettings = false })
    }
}
