package com.zelnix.ai.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.zelnix.ai.ui.dashboard.DashboardScreen
import com.zelnix.ai.ui.feature.FeatureDetailScreen
import com.zelnix.ai.ui.orb.AssistantScreen
import com.zelnix.ai.ui.settings.SettingsScreen

/** App navigation graph: dashboard, assistant (Orb), settings and feature details. */
@Composable
fun ZelnixNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Routes.DASHBOARD,
        modifier = modifier
    ) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenFeature = { navController.navigate(Routes.feature(it)) },
                onOpenAssistant = { navController.navigate(Routes.ASSISTANT) }
            )
        }

        composable(Routes.ASSISTANT) {
            AssistantScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenFeature = { navController.navigate(Routes.feature(it)) }
            )
        }

        composable(
            route = Routes.FEATURE_PATTERN,
            arguments = listOf(
                navArgument(Routes.FEATURE_ARG) { type = NavType.IntType }
            )
        ) { entry ->
            val featureId = entry.arguments?.getInt(Routes.FEATURE_ARG) ?: -1
            FeatureDetailScreen(
                featureId = featureId,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
