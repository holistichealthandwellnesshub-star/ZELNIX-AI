package com.zelnix.ai.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navOptions
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.ui.aisettings.AiSettingsScreen
import com.zelnix.ai.ui.chat.ChatListScreen
import com.zelnix.ai.ui.chat.ChatScreen
import com.zelnix.ai.ui.common.GuestGate
import com.zelnix.ai.ui.common.LoadingScreen
import com.zelnix.ai.ui.dashboard.DashboardScreen
import com.zelnix.ai.ui.feature.FeatureDetailScreen
import com.zelnix.ai.ui.language.LanguageScreen
import com.zelnix.ai.ui.memory.MemoryScreen
import com.zelnix.ai.ui.permission.PermissionsScreen
import com.zelnix.ai.ui.personalization.PersonalizationScreen
import com.zelnix.ai.ui.profile.AppViewModel
import com.zelnix.ai.ui.profile.ProfileScreen
import com.zelnix.ai.ui.settings.SettingsScreen
import com.zelnix.ai.ui.voice.VoiceScreen
import com.zelnix.ai.ui.voice.VoiceSettingsScreen
import com.zelnix.ai.ui.wake.WakeWordScreen

/** Prevents a double tap from stacking the same screen twice. */
private val SingleTop = navOptions { launchSingleTop = true }

private fun NavHostController.openRoute(route: String) = navigate(route, SingleTop)

@Composable
private fun Guarded(
    route: String,
    profile: ProfileId,
    navController: NavHostController,
    content: @Composable () -> Unit
) {
    GuestGate(
        route = route,
        profile = profile,
        onBack = { navController.popBackStack() },
        onOpenProfile = { navController.openRoute(Routes.PROFILE) },
        content = content
    )
}

/**
 * App navigation graph. Nothing is shown until the active profile is known. Switching profile
 * returns to the dashboard, so no screen of one profile stays open for the other.
 */
@Composable
fun ZelnixNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    appViewModel: AppViewModel = viewModel(factory = AppViewModel.Factory)
) {
    val profile by appViewModel.profile.collectAsStateWithLifecycle()
    var lastProfile by remember { mutableStateOf<ProfileId?>(null) }

    LaunchedEffect(profile) {
        if (AccessPolicy.profileChanged(lastProfile, profile)) {
            navController.navigate(Routes.DASHBOARD) {
                popUpTo(Routes.DASHBOARD) { inclusive = true }
            }
        }
        lastProfile = profile
    }

    val current = profile
    if (current == null) {
        LoadingScreen(modifier)
        return
    }

    val openFeatureInfo: (Int) -> Unit = { navController.openRoute(Routes.feature(it)) }

    NavHost(
        navController = navController,
        startDestination = Routes.DASHBOARD,
        modifier = modifier
    ) {
        composable(Routes.DASHBOARD) {
            Guarded(Routes.DASHBOARD, current, navController) {
                DashboardScreen(
                    onOpenSettings = { navController.openRoute(Routes.SETTINGS) },
                    onOpenFeature = { navController.openRoute(Routes.destinationForFeature(it)) },
                    onOpenAssistant = { navController.openRoute(Routes.voice(null)) },
                    onOpenAiSettings = { navController.openRoute(Routes.AI_SETTINGS) },
                    onOpenProfile = { navController.openRoute(Routes.PROFILE) }
                )
            }
        }

        composable(Routes.SETTINGS) {
            Guarded(Routes.SETTINGS, current, navController) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenFeature = { navController.openRoute(Routes.destinationForFeature(it)) }
                )
            }
        }

        composable(Routes.AI_SETTINGS) {
            Guarded(Routes.AI_SETTINGS, current, navController) {
                AiSettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenFeatureInfo = openFeatureInfo
                )
            }
        }

        composable(Routes.CHAT_LIST) {
            Guarded(Routes.CHAT_LIST, current, navController) {
                ChatListScreen(
                    onBack = { navController.popBackStack() },
                    onOpenChat = { navController.openRoute(Routes.chat(it)) },
                    onOpenFeatureInfo = { navController.openRoute(Routes.feature(13)) }
                )
            }
        }

        composable(
            route = Routes.CHAT_PATTERN,
            arguments = listOf(navArgument(Routes.CHAT_ARG) { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong(Routes.CHAT_ARG) ?: Routes.NEW_CHAT_ID
            Guarded(Routes.CHAT_PATTERN, current, navController) {
                ChatScreen(
                    chatId = id.takeIf { it != Routes.NEW_CHAT_ID },
                    onBack = { navController.popBackStack() },
                    onOpenAiSettings = { navController.openRoute(Routes.AI_SETTINGS) },
                    onOpenVoice = { navController.openRoute(Routes.voice(it)) }
                )
            }
        }

        composable(
            route = Routes.VOICE_PATTERN,
            arguments = listOf(navArgument(Routes.VOICE_ARG) { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong(Routes.VOICE_ARG) ?: Routes.NEW_CHAT_ID
            Guarded(Routes.VOICE_PATTERN, current, navController) {
                VoiceScreen(
                    chatId = id.takeIf { it != Routes.NEW_CHAT_ID },
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.openRoute(Routes.VOICE_SETTINGS) },
                    onOpenChat = { navController.openRoute(Routes.chat(it)) },
                    onOpenWakeWord = { navController.openRoute(Routes.WAKE_WORD) },
                    onOpenFeatureInfo = openFeatureInfo
                )
            }
        }

        composable(Routes.VOICE_SETTINGS) {
            Guarded(Routes.VOICE_SETTINGS, current, navController) {
                VoiceSettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenFeatureInfo = openFeatureInfo
                )
            }
        }

        composable(Routes.PERMISSIONS) {
            Guarded(Routes.PERMISSIONS, current, navController) {
                PermissionsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenFeatureInfo = openFeatureInfo
                )
            }
        }

        composable(Routes.WAKE_WORD) {
            Guarded(Routes.WAKE_WORD, current, navController) {
                WakeWordScreen(
                    onBack = { navController.popBackStack() },
                    onOpenPermissions = { navController.openRoute(Routes.PERMISSIONS) },
                    onOpenFeatureInfo = openFeatureInfo
                )
            }
        }

        composable(Routes.MEMORY) {
            Guarded(Routes.MEMORY, current, navController) {
                MemoryScreen(
                    onBack = { navController.popBackStack() },
                    onOpenFeatureInfo = openFeatureInfo
                )
            }
        }

        composable(Routes.PERSONALIZATION) {
            Guarded(Routes.PERSONALIZATION, current, navController) {
                PersonalizationScreen(
                    onBack = { navController.popBackStack() },
                    onOpenLanguage = { navController.openRoute(Routes.LANGUAGE) },
                    onOpenFeatureInfo = openFeatureInfo
                )
            }
        }

        composable(Routes.LANGUAGE) {
            Guarded(Routes.LANGUAGE, current, navController) {
                LanguageScreen(
                    onBack = { navController.popBackStack() },
                    onOpenVoiceSettings = { navController.openRoute(Routes.VOICE_SETTINGS) },
                    onOpenFeatureInfo = openFeatureInfo
                )
            }
        }

        composable(Routes.PROFILE) {
            Guarded(Routes.PROFILE, current, navController) {
                ProfileScreen(
                    onBack = { navController.popBackStack() },
                    onOpenFeatureInfo = openFeatureInfo
                )
            }
        }

        composable(
            route = Routes.FEATURE_PATTERN,
            arguments = listOf(navArgument(Routes.FEATURE_ARG) { type = NavType.IntType })
        ) { entry ->
            val featureId = entry.arguments?.getInt(Routes.FEATURE_ARG) ?: -1
            Guarded(Routes.FEATURE_PATTERN, current, navController) {
                FeatureDetailScreen(
                    featureId = featureId,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
