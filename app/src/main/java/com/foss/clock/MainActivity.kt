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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.foss.clock.app.ClockApplication
import kotlinx.coroutines.launch
import com.foss.clock.domain.alarm.PreflightChecker
import com.foss.clock.service.AlarmForegroundService
import com.foss.clock.service.PowerMenuGuardController
import com.foss.clock.service.TimerForegroundService
import com.foss.clock.ui.alarm.AlarmListScreen
import com.foss.clock.ui.ringing.AlarmActivity
import com.foss.clock.ui.settings.SettingsSheet
import com.foss.clock.ui.theme.AccentPreset
import com.foss.clock.ui.theme.AtmosphericBackground
import com.foss.clock.ui.theme.FalarmyMotion
import com.foss.clock.ui.theme.FalarmyTheme
import com.foss.clock.ui.theme.LocalIsDarkTheme
import com.foss.clock.ui.theme.ThemeMode
import com.foss.clock.ui.theme.frostedGlass
import com.foss.clock.ui.theme.snappyPressScale
import com.foss.clock.ui.timer.TimerScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        val initialTab = intent?.getIntExtra(EXTRA_INITIAL_TAB, 0) ?: 0
        val userPreferences = (application as ClockApplication).container.userPreferences

        setContent {
            val accentName by userPreferences.accentColorName.collectAsStateWithLifecycle(
                initialValue = "OCHRE"
            )
            val themeModeName by userPreferences.themeModeName.collectAsStateWithLifecycle(
                initialValue = "SYSTEM"
            )
            val themeMode = ThemeMode.fromName(themeModeName)
            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }
            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
            }
            FalarmyTheme(
                themeMode = themeMode,
                accentPreset = AccentPreset.fromName(accentName)
            ) {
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
        } else if (AlarmForegroundService.snoozeState.value == null) {
            val prefs = (application as ClockApplication).container.userPreferences
            lifecycleScope.launch {
                val snoozed = prefs.getSnoozedAlarmStateOnce()
                if (snoozed != null && snoozed.snoozeUntilMillis > System.currentTimeMillis()) {
                    val resumeIntent = Intent(this@MainActivity, AlarmForegroundService::class.java).apply {
                        action = AlarmForegroundService.ACTION_RESUME_SNOOZE
                    }
                    startForegroundService(resumeIntent)
                }
            }
        }
    }

    companion object {
        const val EXTRA_INITIAL_TAB = "extra_initial_tab"
    }
}

@Composable
private fun FalarmyRoot(initialTab: Int = 0) {
    val context = LocalContext.current
    val container = (context.applicationContext as ClockApplication).container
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

    AtmosphericBackground(
        orbShiftProgress = if (selectedTab == 0) 0f else 1f
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                FalarmyBottomBar(
                    selectedTab = selectedTab,
                    onSelectTab = { tab ->
                        if (tab != selectedTab) {
                            container.haptics.buttonClick()
                            selectedTab = tab
                        }
                    },
                    onOpenSettings = {
                        container.haptics.buttonClick()
                        showSettings = true
                    }
                )
            }
        ) { innerPadding ->
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(animationSpec = FalarmyMotion.TabSlideInTween) { width ->
                        if (forward) width / 10 else -width / 10
                    } + scaleIn(
                        initialScale = 0.985f,
                        animationSpec = FalarmyMotion.SnappyFloatSpring
                    ) + fadeIn(animationSpec = FalarmyMotion.QuickFadeInTween)) togetherWith
                        (slideOutHorizontally(animationSpec = FalarmyMotion.TabSlideOutTween) { width ->
                            if (forward) -width / 14 else width / 14
                        } + fadeOut(animationSpec = FalarmyMotion.QuickFadeOutTween))
                },
                label = "mainTabTransition",
                modifier = Modifier.fillMaxSize()
            ) { tab ->
                when (tab) {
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
        }
    }

    if (showSettings) {
        SettingsSheet(onDismiss = { showSettings = false })
    }
}

@Composable
private fun FalarmyBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onOpenSettings: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val pillColor = if (isDark) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f)
    } else {
        MaterialTheme.colorScheme.primary
    }
    val activeIndicatorColor = if (isDark) {
        Color(0xFFF5F3EC)
    } else {
        Color.White
    }
    val activeContentColor = if (isDark) {
        Color(0xFF1C1910)
    } else {
        MaterialTheme.colorScheme.primary
    }
    val inactiveContentColor = if (isDark) {
        Color(0xFFE6E1D3).copy(alpha = 0.85f)
    } else {
        Color.White.copy(alpha = 0.9f)
    }

    val settingsInteraction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Floating frosted accent capsule with smoothly sliding white pill indicator
        Box(
            modifier = Modifier
                .weight(1f)
                .height(62.dp)
                .frostedGlass(
                    shape = CircleShape,
                    fillAlpha = 0.86f,
                    shadowElevation = if (isDark) 12.dp else 10.dp,
                    borderWidth = 1.dp,
                    accentTint = pillColor
                )
                .padding(5.dp)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val tabWidth = maxWidth / 2
                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidth * selectedTab,
                    animationSpec = FalarmyMotion.SnappyDpSpring,
                    label = "floatingTabIndicator"
                )

                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .shadow(
                            elevation = 4.dp,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = 0.12f),
                            spotColor = Color.Black.copy(alpha = 0.14f)
                        )
                        .clip(CircleShape)
                        .background(activeIndicatorColor)
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    FloatingTabItem(
                        label = stringResource(R.string.tab_alarm),
                        icon = Icons.Outlined.Alarm,
                        selected = selectedTab == 0,
                        activeColor = activeContentColor,
                        inactiveColor = inactiveContentColor,
                        onClick = { onSelectTab(0) },
                        modifier = Modifier.weight(1f)
                    )
                    FloatingTabItem(
                        label = stringResource(R.string.tab_timer),
                        icon = Icons.Outlined.Timer,
                        selected = selectedTab == 1,
                        activeColor = activeContentColor,
                        inactiveColor = inactiveContentColor,
                        onClick = { onSelectTab(1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Detached frosted rounded-square tonal menu/settings button
        Box(
            modifier = Modifier
                .size(62.dp)
                .snappyPressScale(settingsInteraction, pressedScale = 0.90f)
                .frostedGlass(
                    shape = RoundedCornerShape(22.dp),
                    fillAlpha = 0.72f,
                    shadowElevation = if (isDark) 10.dp else 8.dp,
                    borderWidth = 1.dp,
                    accentTint = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else Color(0xFFEBE7DC)
                )
                .clickable(
                    interactionSource = settingsInteraction,
                    indication = null,
                    onClick = onOpenSettings
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = "Settings",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun FloatingTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val contentColor by animateColorAsState(
        targetValue = if (selected) activeColor else inactiveColor,
        animationSpec = FalarmyMotion.ColorCrossfadeTween,
        label = "floatingTabContentColor"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 0.96f,
        animationSpec = FalarmyMotion.PopScaleSpring,
        label = "floatingTabIconScale"
    )

    Row(
        modifier = modifier
            .fillMaxHeight()
            .snappyPressScale(interactionSource, pressedScale = 0.92f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor
        )
    }
}
