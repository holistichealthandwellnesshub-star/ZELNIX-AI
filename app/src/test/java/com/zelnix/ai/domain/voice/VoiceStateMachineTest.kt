package com.zelnix.ai.domain.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceStateMachineTest {

    private val machine = VoiceStateMachine()

    @Test
    fun fullConversationTurn() {
        assertEquals(VoiceState.IDLE, machine.state.value)
        assertTrue(machine.dispatch(VoiceEvent.ListenStarted))
        assertEquals(VoiceState.LISTENING, machine.state.value)
        assertTrue(machine.dispatch(VoiceEvent.ThinkingStarted))
        assertEquals(VoiceState.THINKING, machine.state.value)
        assertTrue(machine.dispatch(VoiceEvent.SpeakingStarted))
        assertEquals(VoiceState.SPEAKING, machine.state.value)
        assertTrue(machine.dispatch(VoiceEvent.SpeakingFinished))
        assertEquals(VoiceState.IDLE, machine.state.value)
    }

    @Test
    fun interruptingSpeechThenListeningAgain() {
        machine.dispatch(VoiceEvent.SpeakingStarted)
        assertTrue(machine.dispatch(VoiceEvent.Interrupted))
        assertEquals(VoiceState.INTERRUPTED, machine.state.value)
        assertTrue(machine.dispatch(VoiceEvent.ListenStarted))
        assertEquals(VoiceState.LISTENING, machine.state.value)
    }

    @Test
    fun bargeInGoesStraightFromSpeakingToListening() {
        machine.dispatch(VoiceEvent.SpeakingStarted)
        assertTrue(machine.dispatch(VoiceEvent.ListenStarted))
        assertEquals(VoiceState.LISTENING, machine.state.value)
    }

    @Test
    fun invalidEventsAreIgnoredAndChangeNothing() {
        assertFalse(machine.dispatch(VoiceEvent.SpeakingFinished))
        assertFalse(machine.dispatch(VoiceEvent.Interrupted))
        assertFalse(machine.dispatch(VoiceEvent.Cancelled))
        assertEquals(VoiceState.IDLE, machine.state.value)

        machine.dispatch(VoiceEvent.ListenStarted)
        assertFalse(machine.dispatch(VoiceEvent.ListenStarted))
        assertFalse(machine.dispatch(VoiceEvent.SpeakingStarted))
        assertEquals(VoiceState.LISTENING, machine.state.value)

        machine.dispatch(VoiceEvent.ThinkingStarted)
        assertFalse(machine.dispatch(VoiceEvent.ListenStarted))
        assertFalse(machine.dispatch(VoiceEvent.ThinkingStarted))
        assertEquals(VoiceState.THINKING, machine.state.value)
    }

    @Test
    fun failureSetsTheErrorAndTheNextActionClearsIt() {
        machine.dispatch(VoiceEvent.ListenStarted)
        machine.dispatch(VoiceEvent.Failed(VoiceError.NoSpeech))
        assertEquals(VoiceState.ERROR, machine.state.value)
        assertEquals(VoiceError.NoSpeech, machine.error.value)

        assertTrue(machine.dispatch(VoiceEvent.ListenStarted))
        assertEquals(VoiceState.LISTENING, machine.state.value)
        assertNull(machine.error.value)
    }

    @Test
    fun cancelOnlyWorksWhileBusy() {
        machine.dispatch(VoiceEvent.ListenStarted)
        assertTrue(machine.dispatch(VoiceEvent.Cancelled))
        assertEquals(VoiceState.IDLE, machine.state.value)

        machine.dispatch(VoiceEvent.ThinkingStarted)
        assertTrue(machine.dispatch(VoiceEvent.Cancelled))
        assertEquals(VoiceState.IDLE, machine.state.value)
    }

    @Test
    fun resetWorksFromEveryState() {
        for (state in VoiceState.entries) {
            assertEquals(VoiceState.IDLE, VoiceTransitions.next(state, VoiceEvent.Reset))
        }
    }

    @Test
    fun failureIsPossibleFromEveryState() {
        for (state in VoiceState.entries) {
            assertEquals(
                VoiceState.ERROR,
                VoiceTransitions.next(state, VoiceEvent.Failed(VoiceError.TtsFailed))
            )
        }
    }

    @Test
    fun typedMessageWhileSpeakingStartsThinking() {
        machine.dispatch(VoiceEvent.SpeakingStarted)
        assertTrue(machine.dispatch(VoiceEvent.ThinkingStarted))
        assertEquals(VoiceState.THINKING, machine.state.value)
    }
}
