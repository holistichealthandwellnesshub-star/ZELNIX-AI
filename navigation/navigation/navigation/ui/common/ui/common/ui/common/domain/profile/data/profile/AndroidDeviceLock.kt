package com.zelnix.ai.data.profile

import android.app.KeyguardManager
import android.content.Context
import com.zelnix.ai.domain.profile.DeviceLock

class AndroidDeviceLock(context: Context) : DeviceLock {

    private val manager = context.applicationContext.getSystemService(KeyguardManager::class.java)

    override fun isSecure(): Boolean = manager?.isDeviceSecure ?: false
}
