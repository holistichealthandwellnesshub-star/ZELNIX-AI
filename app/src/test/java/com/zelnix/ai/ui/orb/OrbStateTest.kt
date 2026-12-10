package com.zelnix.ai.ui.orb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrbStateTest {

    @Test
    fun hasAllSixStates() {
        assertEquals(
            listOf("IDLE", "LISTENING", "THINKING", "SPEAKING", "INTERRUPTED", "ERROR"),
            OrbState.entries.map { it.name }
        )
    }

    @Test
    fun labelsAreUniqueAndNotBlank() {
        assertTrue(OrbState.entries.all { it.label.isNotBlank() })
        assertEquals(6, OrbState.entries.map { it.label }.toSet().size)
    }

    @Test
    fun ripplesOnlyForListeningAndSpeaking() {
        val withRipples = OrbState.entries.filter { it.showRipples }
        assertEquals(listOf(OrbState.LISTENING, OrbState.SPEAKING), withRipples)
    }

    @Test
    fun onlyThinkingShowsSpinner() {
        assertEquals(listOf(OrbState.THINKING), OrbState.entries.filter { it.showSpinner })
    }
}
