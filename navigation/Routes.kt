package com.zelnix.ai.navigation

/** All navigation destinations in one place so route strings are never duplicated. */
object Routes {
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
    const val AI_SETTINGS = "ai_settings"
    const val CHAT_LIST = "chats"
    const val VOICE_SETTINGS = "voice_settings"
    const val PERMISSIONS = "permissions"
    const val WAKE_WORD = "wake_word"
    const val MEMORY = "memory"
    const val PERSONALIZATION = "personalization"
    const val LANGUAGE = "language"
    const val PROFILE = "profile"

    const val FEATURE_ARG = "featureId"
    const val FEATURE_PATTERN = "feature/{$FEATURE_ARG}"

    const val CHAT_ARG = "chatId"
    const val CHAT_PATTERN = "chat/{$CHAT_ARG}"

    const val VOICE_ARG = "voiceChatId"
    const val VOICE_PATTERN = "voice/{$VOICE_ARG}"

    /** Placeholder id meaning "a chat that does not exist yet". */
    const val NEW_CHAT_ID = -1L

    /** Every route pattern in the app. Each must be classified by [AccessPolicy]. */
    val ALL: List<String> = listOf(
        DASHBOARD, SETTINGS, AI_SETTINGS, CHAT_LIST, VOICE_SETTINGS, PERMISSIONS, WAKE_WORD,
        MEMORY, PERSONALIZATION, LANGUAGE, PROFILE, FEATURE_PATTERN, CHAT_PATTERN, VOICE_PATTERN
    )

    /** Route for the detail screen of feature [featureId] (1 to 44). */
    fun feature(featureId: Int): String = "feature/$featureId"

    /** Route for a chat. A null [chatId] opens a new, empty chat. */
    fun chat(chatId: Long?): String = "chat/${chatId ?: NEW_CHAT_ID}"

    /** Route for the voice screen. A null [chatId] starts a new conversation. */
    fun voice(chatId: Long?): String = "voice/${chatId ?: NEW_CHAT_ID}"

    /** Where a dashboard tile for [featureId] leads: a working screen if one exists, else the detail page. */
    fun destinationForFeature(featureId: Int): String = when (featureId) {
        5, 36 -> AI_SETTINGS
        13 -> CHAT_LIST
        9, 10 -> VOICE_SETTINGS
        11, 25 -> WAKE_WORD
        12 -> voice(null)
        24 -> PERMISSIONS
        15 -> MEMORY
        8, 16, 37 -> PERSONALIZATION
        14 -> LANGUAGE
        17 -> PROFILE
        else -> feature(featureId)
    }
}
