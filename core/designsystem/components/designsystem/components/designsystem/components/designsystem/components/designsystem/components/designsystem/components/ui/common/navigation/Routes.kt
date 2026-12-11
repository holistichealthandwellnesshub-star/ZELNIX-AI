package com.zelnix.ai.navigation

/** All navigation destinations in one place so route strings are never duplicated. */
object Routes {
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
    const val ASSISTANT = "assistant"
    const val AI_SETTINGS = "ai_settings"
    const val CHAT_LIST = "chats"

    const val FEATURE_ARG = "featureId"
    const val FEATURE_PATTERN = "feature/{$FEATURE_ARG}"

    const val CHAT_ARG = "chatId"
    const val CHAT_PATTERN = "chat/{$CHAT_ARG}"

    /** Placeholder id meaning "a chat that does not exist yet". */
    const val NEW_CHAT_ID = -1L

    /** Route for the detail screen of feature [featureId] (1 to 44). */
    fun feature(featureId: Int): String = "feature/$featureId"

    /** Route for a chat. A null [chatId] opens a new, empty chat. */
    fun chat(chatId: Long?): String = "chat/${chatId ?: NEW_CHAT_ID}"

    /** Where a dashboard tile for [featureId] leads: a working screen if one exists, else the detail page. */
    fun destinationForFeature(featureId: Int): String = when (featureId) {
        5, 36 -> AI_SETTINGS
        13 -> CHAT_LIST
        else -> feature(featureId)
    }
}
