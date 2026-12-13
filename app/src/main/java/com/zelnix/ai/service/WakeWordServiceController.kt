package com.zelnix.ai.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.domain.permission.PermissionChecker
import com.zelnix.ai.domain.voice.WakeStartCheck

sealed interface WakeStart {
    /** Android accepted the start request. The runner status shows whether listening really began. */
    data object Started : WakeStart
    data class MissingPermissions(val missing: List<AppPermission>) : WakeStart
    data class NotAllowed(val message: String) : WakeStart
}

/** Starts and stops wake-word listening. Call [start] only while the app is on screen. */
object WakeWordServiceController {

    fun start(context: Context, permissions: PermissionChecker): WakeStart {
        val missing = WakeStartCheck.missing(permissions)
        if (missing.isNotEmpty()) return WakeStart.MissingPermissions(missing)
        return try {
            ContextCompat.startForegroundService(
                context,
                Intent(context, WakeWordService::class.java)
            )
            WakeStart.Started
        } catch (e: Exception) {
            WakeStart.NotAllowed(
                "Android did not allow listening to start right now. Open the app and try " +
                    "again while it is on screen."
            )
        }
    }

    fun stop(context: Context) {
        context.stopService(Intent(context, WakeWordService::class.java))
    }
}
