package com.rudrapatel67.netspeedmonitor

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.rudrapatel67.netspeedmonitor.ui.main.MainScreen
import com.rudrapatel67.netspeedmonitor.ui.settings.SettingsScreen
import com.rudrapatel67.netspeedmonitor.ui.speedtest.SpeedTestHistoryScreen

@Composable
fun MainNavigation() {
  val backStack = rememberNavBackStack(Main)

  NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    entryProvider =
      entryProvider {
        entry<Main> {
          MainScreen(
            onNavigateToSettings = { backStack.add(Settings) },
            onNavigateToHistory = { backStack.add(SpeedTestHistory) },
            modifier = Modifier.fillMaxSize()
          )
        }
        entry<Settings> {
          SettingsScreen(
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.fillMaxSize()
          )
        }
        entry<SpeedTestHistory> {
          SpeedTestHistoryScreen(
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.fillMaxSize()
          )
        }
      },
  )
}


