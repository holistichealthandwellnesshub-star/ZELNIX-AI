package com.zelnix.ai.ui.orb

import com.zelnix.ai.domain.voice.VoiceState
import org.junit.Assert.assertEquals
import org.junit.Test

class OrbMappingTest {

    @Test
    fun everyVoiceStateMapsToTheOrbStateWithTheSameName() {
        VoiceState.entries.forEach { state ->
            assertEquals(state.name, state.toOrbState().name)
        }
    }

    @Test
    fun bothEnumsHaveTheSameNumberOfStates() {
        assertEquals(VoiceState.entries.size, OrbState.entries.size)
    }
}
