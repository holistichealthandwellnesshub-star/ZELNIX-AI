package com.zelnix.ai.data.permission

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.domain.permission.PermissionChecker
import com.zelnix.ai.domain.permission.PermissionStatus

class AndroidPermissionChecker(context: Context) : PermissionChecker {

    private val appContext = context.applicationContext

    override fun status(permission: AppPermission): PermissionStatus {
        val granted = when (permission) {
            // Notifications can be switched off in system settings on every Android version.
            AppPermission.NOTIFICATIONS ->
                NotificationManagerCompat.from(appContext).areNotificationsEnabled()
            AppPermission.MICROPHONE -> hasRuntimePermission(permission)
        }
        return if (granted) PermissionStatus.GRANTED else PermissionStatus.NOT_GRANTED
    }

    private fun hasRuntimePermission(permission: AppPermission): Boolean {
        if (!permission.isRuntimePermissionAt(Build.VERSION.SDK_INT)) return true
        return ContextCompat.checkSelfPermission(appContext, permission.manifestName) ==
            PackageManager.PERMISSION_GRANTED
    }
}
