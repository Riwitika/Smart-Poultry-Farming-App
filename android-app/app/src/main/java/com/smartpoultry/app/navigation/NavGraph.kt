package com.smartpoultry.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.smartpoultry.app.ui.screens.auth.ForgotPasswordScreen
import com.smartpoultry.app.ui.screens.auth.LoginScreen
import com.smartpoultry.app.ui.screens.auth.RegisterScreen
import com.smartpoultry.app.ui.screens.dashboard.DashboardScreen
import com.smartpoultry.app.ui.screens.environmental.EnvironmentalScreen
import com.smartpoultry.app.ui.screens.history.HistoryScreen
import com.smartpoultry.app.ui.screens.prediction.PredictionScreen
import com.smartpoultry.app.ui.screens.profile.ProfileScreen
import com.smartpoultry.app.ui.screens.settings.SettingsScreen
import com.smartpoultry.app.ui.screens.splash.SplashScreen
import com.smartpoultry.app.util.FeatureFlags

@Composable
fun NavGraph(
    navController: NavHostController
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToDashboard = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Login.route) {
            LoginScreen(
                onNavigateToDashboard = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                },
                onNavigateToForgotPassword = {
                    navController.navigate(Screen.ForgotPassword.route)
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                onNavigateToDashboard = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToLogin = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.ForgotPassword.route) {
            ForgotPasswordScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Dashboard.route) {
            DashboardScreen(
                navController = navController,
                onNavigateToPrediction = { navController.navigate(Screen.Prediction.route) },
                onNavigateToHistory = { navController.navigate(Screen.History.route) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                onNavigateToEnvironmental = {
                    if (FeatureFlags.ENABLE_ENVIRONMENTAL_MONITORING) {
                        navController.navigate(Screen.Environmental.route)
                    }
                }
            )
        }

        if (FeatureFlags.ENABLE_ENVIRONMENTAL_MONITORING) {
            composable(Screen.Environmental.route) {
                EnvironmentalScreen(
                    navController = navController,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        composable(Screen.Prediction.route) {
            PredictionScreen(
                navController = navController,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.History.route) {
            HistoryScreen(
                navController = navController,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                navController = navController,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Dashboard.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Dashboard.route) { inclusive = true }
                    }
                }
            )
        }
    }
}
