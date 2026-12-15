package com.zelnix.ai.domain.permission

enum class PermissionFix { REQUEST_DIALOG, OPEN_NOTIFICATION_SETTINGS }

/** How the user can grant this permission on Android [sdk]. */
fun AppPermission.fixAt(sdk: Int): PermissionFix = when (this) {
    AppPermission.MICROPHONE, AppPermission.CONTACTS -> PermissionFix.REQUEST_DIALOG
    AppPermission.NOTIFICATIONS ->
        if (isRuntimePermissionAt(sdk)) PermissionFix.REQUEST_DIALOG
        else PermissionFix.OPEN_NOTIFICATION_SETTINGS
}
