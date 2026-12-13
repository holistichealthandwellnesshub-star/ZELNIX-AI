package com.zelnix.ai.ui.orb

import com.zelnix.ai.domain.voice.VoiceState

/** The Orb shows the real voice state, one to one. */
fun VoiceState.toOrbState(): OrbState = when (this) {
    VoiceState.IDLE -> OrbState.IDLE
    VoiceState.LISTENING -> OrbState.LISTENING
    VoiceState.THINKING -> OrbState.THINKING
    VoiceState.SPEAKING -> OrbState.SPEAKING
    VoiceState.INTERRUPTED -> OrbState.INTERRUPTED
    VoiceState.ERROR -> OrbState.ERROR
}
