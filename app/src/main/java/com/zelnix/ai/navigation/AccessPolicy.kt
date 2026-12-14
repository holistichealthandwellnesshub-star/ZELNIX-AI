package com.zelnix.ai.navigation

import com.zelnix.ai.domain.model.profile.ProfileId

/**
 * Which screens each profile may open. A guest may only open routes on [guestAllowed], so any
 * route nobody classified is blocked. Guests cannot reach screens that hold the owner's API
 * keys or use the microphone in the background.
 */
object AccessPolicy {
    val guestRestricted: Set<String> = setOf(Routes.AI_SETTINGS, Routes.VOICE_SETTINGS, Routes.WAKE_WORD)

    val guestAllowed: Set<String> = Routes.ALL.toSet() - guestRestricted

    fun isAllowed(route: String, profile: ProfileId): Boolean = when (profile) {
        ProfileId.OWNER -> true
        ProfileId.GUEST -> guestAllowed.any { allowed -> matchesRoute(route, allowed) }
    }

    private fun matchesRoute(route: String, allowed: String): Boolean = when (allowed) {
        Routes.CHAT_PATTERN -> route.startsWith("chat/") &&
            route.removePrefix("chat/").toLongOrNull() != null
        Routes.VOICE_PATTERN -> route.startsWith("voice/") &&
            route.removePrefix("voice/").toLongOrNull() != null
        Routes.FEATURE_PATTERN -> route.startsWith("feature/") &&
            route.removePrefix("feature/").toIntOrNull() != null
        else -> route == allowed
    }

    /** True when the screens on the back stack no longer belong to the active profile. */
    fun profileChanged(previous: ProfileId?, current: ProfileId?): Boolean =
        previous != null && current != null && previous != current

    fun restrictedReason(route: String): String = when (route) {
        Routes.AI_SETTINGS ->
            "AI Model settings hold the owner's API keys and provider choices, so only the owner can open them."
        Routes.VOICE_SETTINGS ->
            "Voice settings include the owner's ElevenLabs key, so only the owner can open them."
        Routes.WAKE_WORD ->
            "Wake word listening uses the microphone in the background, so only the owner can start it."
        else -> "This screen is not available in guest mode."
    }
}
