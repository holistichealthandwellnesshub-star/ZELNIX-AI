package com.zelnix.ai.domain.permission

/**
 * Permissions the app can ask for, with the plain-language reason shown before asking.
 * [minSdk] is the first Android version where the permission exists. Later phases add more.
 */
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
    ),
    CONTACTS(
        manifestName = "android.permission.READ_CONTACTS",
        title = "Contacts",
        reason = "Needed only when you ask ZELNIX AI to find a contact or call one by name. " +
            "Contacts are read on this phone at that moment. In this version they are never " +
            "sent to your AI provider and never stored by the app.",
        minSdk = 1
    );

    /** True if the system asks the user for this permission on Android [sdk]. */
    fun isRuntimePermissionAt(sdk: Int): Boolean = sdk >= minSdk
}

enum class PermissionStatus {
    GRANTED,
    NOT_GRANTED
}
