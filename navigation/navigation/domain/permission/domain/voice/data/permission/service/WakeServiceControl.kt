package com.zelnix.ai.service

import android.content.Context
import com.zelnix.ai.domain.permission.PermissionChecker

/** Starts and stops wake-word listening. An interface so ViewModels can be tested without Android. */
interface WakeServiceControl {
    fun start(): WakeStart
    fun stop()
}

class AndroidWakeServiceControl(
    context: Context,
    private val permissions: PermissionChecker
) : WakeServiceControl {

    private val appContext = context.applicationContext

    override fun start(): WakeStart = WakeWordServiceController.start(appContext, permissions)

    override fun stop() = WakeWordServiceController.stop(appContext)
}
