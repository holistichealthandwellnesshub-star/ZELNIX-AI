package com.zelnix.ai.navigation

/** All navigation destinations in one place so route strings are never duplicated. */
object Routes {
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
    const val ASSISTANT = "assistant"

    const val FEATURE_ARG = "featureId"
    const val FEATURE_PATTERN = "feature/{$FEATURE_ARG}"

    /** Builds the route for the detail screen of feature [featureId] (1 to 44). */
    fun feature(featureId: Int): String = "feature/$featureId"
}
