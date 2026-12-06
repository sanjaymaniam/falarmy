package com.foss.clock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.foss.clock.ui.alarm.AlarmListScreen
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

        setContent {
            FalarmyTheme {
                FalarmyRoot()
            }
        }
    }
}

@Composable
private fun FalarmyRoot() {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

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
            0 -> AlarmListScreen(modifier = Modifier.padding(innerPadding))
            else -> TimerScreen(modifier = Modifier.padding(innerPadding))
        }
    }
}
