package com.zelnix.ai.testing

import com.zelnix.ai.domain.profile.DeviceLock

class FakeDeviceLock(var secure: Boolean = true) : DeviceLock {
    override fun isSecure(): Boolean = secure
}
