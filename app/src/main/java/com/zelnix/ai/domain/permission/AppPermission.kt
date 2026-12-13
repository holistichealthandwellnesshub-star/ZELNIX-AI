package com.zelnix.ai.domain.permission

/** Permissions and the plain-language reason shown before requesting them. */
enum class AppPermission(
    val manifestName: String,
    val title: String,
    val reason: String,
    val minSdk: Int
) {
    MICROPHONE(
        manifestName = "android.permission.RECORD_AUDIO",
        title = "Microphone",
        reason = "Needed to hear your voice. ZELNIX AI listens only while the app is " +
            "listening, and a visible indicator or notification is always shown.",
        minSdk = 1
    ),
    NOTIFICATIONS(
        manifestName = "android.permission.POST_NOTIFICATIONS",
        title = "Notifications",
        reason = "Needed to show the visible notification while listening in the background.",
        minSdk = 33
    );

    fun isRuntimePermissionAt(sdk: Int): Boolean = sdk >= minSdk
}

enum class PermissionStatus { GRANTED, NOT_GRANTED }
