package com.zelnix.ai.domain.permission

/** Reads current permission state. Asking the user happens in the UI layer. */
interface PermissionChecker {
    fun status(permission: AppPermission): PermissionStatus

    fun isGranted(permission: AppPermission): Boolean =
        status(permission) == PermissionStatus.GRANTED
}
