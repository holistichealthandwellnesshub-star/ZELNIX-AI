package com.zelnix.ai.domain.profile

/** Whether the phone has a secure screen lock (PIN, pattern, password or biometric). */
fun interface DeviceLock {
    fun isSecure(): Boolean
}
