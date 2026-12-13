package com.zelnix.ai.testing

import com.zelnix.ai.service.WakeServiceControl
import com.zelnix.ai.service.WakeStart

class FakeWakeServiceControl : WakeServiceControl {
    var startResult: WakeStart = WakeStart.Started
    var starts = 0
    var stops = 0

    override fun start(): WakeStart {
        starts++
        return startResult
    }

    override fun stop() {
        stops++
    }
}
