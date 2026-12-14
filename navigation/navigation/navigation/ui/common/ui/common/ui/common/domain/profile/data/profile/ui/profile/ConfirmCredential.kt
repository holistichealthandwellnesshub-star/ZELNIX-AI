package com.zelnix.ai.ui.profile

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent

/** Builds Android's own screen-lock confirmation screen. Returns null if the phone has no secure lock. */
object ConfirmCredential {
    fun intent(context: Context, title: String, description: String): Intent? {
        val manager = context.getSystemService(KeyguardManager::class.java) ?: return null
        if (!manager.isDeviceSecure) return null
        return manager.createConfirmDeviceCredentialIntent(title, description)
    }
}
