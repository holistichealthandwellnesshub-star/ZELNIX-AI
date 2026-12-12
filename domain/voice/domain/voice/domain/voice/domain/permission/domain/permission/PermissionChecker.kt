package com.zelnix.ai.domain.permission

/** Reads the current state of a permission. Asking the user happens in the UI layer. */
interface PermissionChecker {
    fun status(permission: AppPermission): PermissionStatus

    fun isGranted(permission: AppPermission): Boolean =
        status(permission) == PermissionStatus.GRANTED
}
