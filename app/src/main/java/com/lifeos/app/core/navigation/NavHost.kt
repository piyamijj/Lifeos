package com.lifeos.app.core.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.lifeos.app.feature.ai.chat.AiChatScreen
import com.lifeos.app.feature.ai.solver.SolverScreen
import com.lifeos.app.feature.ai.teacher.TeacherScreen
import com.lifeos.app.feature.browser.BrowserScreen
import com.lifeos.app.feature.calculator.CalculatorScreen
import com.lifeos.app.feature.dashboard.DashboardScreen
import com.lifeos.app.feature.heartrate.HeartRateScreen
import com.lifeos.app.feature.location.LocationScreen
import com.lifeos.app.feature.news.NewsScreen
import com.lifeos.app.feature.pedometer.PedometerScreen
import com.lifeos.app.feature.settings.SettingsScreen
import com.lifeos.app.feature.vless.VlessScreen

sealed class Screen(val route: String) {
    object Dashboard : Screen("dashboard")
    object Calculator : Screen("calculator")
    object Pedometer : Screen("pedometer")
    object Location : Screen("location")
    object HeartRate : Screen("heart_rate")
    object News : Screen("news")
    object AiChat : Screen("ai_chat")
    object Teacher : Screen("teacher")
    object Solver : Screen("solver")
    object Vless : Screen("vless")
    object Browser : Screen("browser")
    object Settings : Screen("settings")
}

@Composable
fun LifeOsNavHost(
    navController: NavHostController = rememberNavController(),
    onLanguageToggle: () -> Unit = {}
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Dashboard.route
    ) {
        composable(Screen.Dashboard.route) {
            DashboardScreen(
                navController = navController,
                onLanguageToggle = onLanguageToggle
            )
        }
        composable(Screen.Calculator.route) {
            CalculatorScreen(navController = navController)
        }
        composable(Screen.Pedometer.route) {
            PedometerScreen(navController = navController)
        }
        composable(Screen.Location.route) {
            LocationScreen(navController = navController)
        }
        composable(Screen.HeartRate.route) {
            HeartRateScreen(navController = navController)
        }
        composable(Screen.News.route) {
            NewsScreen(navController = navController)
        }
        composable(Screen.AiChat.route) {
            AiChatScreen(navController = navController)
        }
        composable(Screen.Teacher.route) {
            TeacherScreen(navController = navController)
        }
        composable(Screen.Solver.route) {
            SolverScreen(navController = navController)
        }
        composable(Screen.Vless.route) {
            VlessScreen(navController = navController)
        }
        composable(Screen.Browser.route) {
            BrowserScreen(navController = navController)
        }
        composable(Screen.Settings.route) {
            SettingsScreen(navController = navController)
        }
    }
}
