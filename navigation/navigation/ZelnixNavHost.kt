package com.zelnix.ai.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navOptions
import com.zelnix.ai.ui.aisettings.AiSettingsScreen
import com.zelnix.ai.ui.chat.ChatListScreen
import com.zelnix.ai.ui.chat.ChatScreen
import com.zelnix.ai.ui.dashboard.DashboardScreen
import com.zelnix.ai.ui.feature.FeatureDetailScreen
import com.zelnix.ai.ui.permission.PermissionsScreen
import com.zelnix.ai.ui.settings.SettingsScreen
import com.zelnix.ai.ui.voice.VoiceScreen
import com.zelnix.ai.ui.voice.VoiceSettingsScreen
import com.zelnix.ai.ui.wake.WakeWordScreen

/** Prevents a double tap from stacking the same screen twice. */
private val SingleTop = navOptions { launchSingleTop = true }

private fun NavHostController.openRoute(route: String) = navigate(route, SingleTop)

/** App navigation graph. */
@Composable
fun ZelnixNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val openFeatureInfo: (Int) -> Unit = { navController.openRoute(Routes.feature(it)) }

    NavHost(
        navController = navController,
        startDestination = Routes.DASHBOARD,
        modifier = modifier
    ) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onOpenSettings = { navController.openRoute(Routes.SETTINGS) },
                onOpenFeature = { navController.openRoute(Routes.destinationForFeature(it)) },
                onOpenAssistant = { navController.openRoute(Routes.voice(null)) },
                onOpenAiSettings = { navController.openRoute(Routes.AI_SETTINGS) }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenFeature = { navController.openRoute(Routes.destinationForFeature(it)) }
            )
        }

        composable(Routes.AI_SETTINGS) {
            AiSettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenFeatureInfo = { navController.openRoute(Routes.feature(36)) }
            )
        }

        composable(Routes.CHAT_LIST) {
            ChatListScreen(
                onBack = { navController.popBackStack() },
                onOpenChat = { navController.openRoute(Routes.chat(it)) },
                onOpenFeatureInfo = { navController.openRoute(Routes.feature(13)) }
            )
        }

        composable(
            route = Routes.CHAT_PATTERN,
            arguments = listOf(navArgument(Routes.CHAT_ARG) { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong(Routes.CHAT_ARG) ?: Routes.NEW_CHAT_ID
            ChatScreen(
                chatId = id.takeIf { it != Routes.NEW_CHAT_ID },
                onBack = { navController.popBackStack() },
                onOpenAiSettings = { navController.openRoute(Routes.AI_SETTINGS) },
                onOpenVoice = { navController.openRoute(Routes.voice(it)) }
            )
        }

        composable(
            route = Routes.VOICE_PATTERN,
            arguments = listOf(navArgument(Routes.VOICE_ARG) { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong(Routes.VOICE_ARG) ?: Routes.NEW_CHAT_ID
            VoiceScreen(
                chatId = id.takeIf { it != Routes.NEW_CHAT_ID },
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.openRoute(Routes.VOICE_SETTINGS) },
                onOpenChat = { navController.openRoute(Routes.chat(it)) },
                onOpenWakeWord = { navController.openRoute(Routes.WAKE_WORD) },
                onOpenFeatureInfo = openFeatureInfo
            )
        }

        composable(Routes.VOICE_SETTINGS) {
            VoiceSettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenFeatureInfo = openFeatureInfo
            )
        }

        composable(Routes.PERMISSIONS) {
            PermissionsScreen(
                onBack = { navController.popBackStack() },
                onOpenFeatureInfo = openFeatureInfo
            )
        }

        composable(Routes.WAKE_WORD) {
            WakeWordScreen(
                onBack = { navController.popBackStack() },
                onOpenPermissions = { navController.openRoute(Routes.PERMISSIONS) },
                onOpenFeatureInfo = openFeatureInfo
            )
        }

        composable(
            route = Routes.FEATURE_PATTERN,
            arguments = listOf(navArgument(Routes.FEATURE_ARG) { type = NavType.IntType })
        ) { entry ->
            val featureId = entry.arguments?.getInt(Routes.FEATURE_ARG) ?: -1
            FeatureDetailScreen(
                featureId = featureId,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
