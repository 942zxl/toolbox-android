package com.toolbox.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.toolbox.app.data.ThemeMode
import com.toolbox.app.data.UserPreferences
import com.toolbox.app.tools.alarm.AlarmRoute
import com.toolbox.app.tools.alarm.AlarmScreen
import com.toolbox.app.tools.astronomy.AstronomyRoute
import com.toolbox.app.tools.astronomy.AstronomyScreen
import com.toolbox.app.tools.calculator.CalculatorRoute
import com.toolbox.app.tools.calculator.CalculatorScreen
import com.toolbox.app.tools.converter.ConverterRoute
import com.toolbox.app.tools.converter.ConverterScreen
import com.toolbox.app.tools.qrcode.QrCodeRoute
import com.toolbox.app.tools.qrcode.QrCodeScreen
import com.toolbox.app.tools.timer.TimerRoute
import com.toolbox.app.tools.timer.TimerScreen
import com.toolbox.app.ui.home.HomeRoute
import com.toolbox.app.ui.home.HomeScreen
import com.toolbox.app.ui.settings.SettingsRoute
import com.toolbox.app.ui.settings.SettingsScreen
import com.toolbox.app.ui.theme.ToolboxTheme

@Composable
fun ToolboxApp() {
    val context = LocalContext.current
    val themeMode by UserPreferences.themeMode(context)
        .collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    ToolboxTheme(darkTheme = darkTheme, dynamicColor = true) {
        val navController = rememberNavController()
        val back: () -> Unit = { navController.popBackStack() }
        NavHost(navController = navController, startDestination = HomeRoute) {
            composable<HomeRoute> {
                HomeScreen(
                    onOpenTool = { navController.navigate(it.route) },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                )
            }
            composable<SettingsRoute> { SettingsScreen(onBack = back) }
            composable<ConverterRoute> { ConverterScreen(onBack = back) }
            composable<CalculatorRoute> { CalculatorScreen(onBack = back) }
            composable<TimerRoute> { TimerScreen(onBack = back) }
            composable<AlarmRoute> { AlarmScreen(onBack = back) }
            composable<QrCodeRoute> { QrCodeScreen(onBack = back) }
            composable<AstronomyRoute> { AstronomyScreen(onBack = back) }
        }
    }
}
