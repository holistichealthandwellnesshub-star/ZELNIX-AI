package com.zelnix.ai.domain.voice

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface VoiceEvent {
    data object ListenStarted : VoiceEvent
    data object ThinkingStarted : VoiceEvent
    data object SpeakingStarted : VoiceEvent
    data object SpeakingFinished : VoiceEvent
    data object Interrupted : VoiceEvent
    data object Cancelled : VoiceEvent
    data object Reset : VoiceEvent
    data class Failed(val error: VoiceError) : VoiceEvent
}

/** Pure transition table. Returns null when the event makes no sense in that state. */
object VoiceTransitions {
    fun next(state: VoiceState, event: VoiceEvent): VoiceState? = when (event) {
        VoiceEvent.Reset -> VoiceState.IDLE
        is VoiceEvent.Failed -> VoiceState.ERROR

        VoiceEvent.ListenStarted -> when (state) {
            VoiceState.IDLE, VoiceState.SPEAKING, VoiceState.INTERRUPTED, VoiceState.ERROR ->
                VoiceState.LISTENING
            VoiceState.LISTENING, VoiceState.THINKING -> null
        }

        VoiceEvent.ThinkingStarted -> when (state) {
            VoiceState.IDLE, VoiceState.LISTENING, VoiceState.SPEAKING,
            VoiceState.INTERRUPTED, VoiceState.ERROR -> VoiceState.THINKING
            VoiceState.THINKING -> null
        }

        VoiceEvent.SpeakingStarted -> when (state) {
            VoiceState.IDLE, VoiceState.THINKING, VoiceState.INTERRUPTED, VoiceState.ERROR ->
                VoiceState.SPEAKING
            VoiceState.LISTENING, VoiceState.SPEAKING -> null
        }

        VoiceEvent.SpeakingFinished ->
            if (state == VoiceState.SPEAKING) VoiceState.IDLE else null

        VoiceEvent.Interrupted ->
            if (state == VoiceState.SPEAKING) VoiceState.INTERRUPTED else null

        VoiceEvent.Cancelled -> when (state) {
            VoiceState.LISTENING, VoiceState.THINKING, VoiceState.SPEAKING -> VoiceState.IDLE
            else -> null
        }
    }
}

/** Holds the current [VoiceState] and the error that caused [VoiceState.ERROR], if any. */
class VoiceStateMachine {

    private val _state = MutableStateFlow(VoiceState.IDLE)
    val state: StateFlow<VoiceState> = _state.asStateFlow()

    private val _error = MutableStateFlow<VoiceError?>(null)
    val error: StateFlow<VoiceError?> = _error.asStateFlow()

    /** Applies [event]. Returns false, and changes nothing, if it is not allowed in the current state. */
    @Synchronized
    fun dispatch(event: VoiceEvent): Boolean {
        val next = VoiceTransitions.next(_state.value, event) ?: return false
        // The error is set before the state, so anyone who sees ERROR also sees why.
        _error.value = (event as? VoiceEvent.Failed)?.error
        _state.value = next
        return true
    }
}
