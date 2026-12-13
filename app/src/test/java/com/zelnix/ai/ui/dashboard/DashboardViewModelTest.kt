package com.zelnix.ai.ui.dashboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardViewModelTest {

    @Test
    fun countsMatchTheRegistry() {
        val state = DashboardViewModel().uiState.value
        assertEquals(44, state.totalFeatures)
        assertEquals(0, state.implementedCount)
        assertEquals(13, state.partialCount)
        assertEquals(2, state.needsSetupCount)
        assertEquals(29, state.plannedCount)
        assertEquals(
            state.totalFeatures,
            state.implementedCount + state.partialCount + state.needsSetupCount + state.plannedCount
        )
    }

    @Test
    fun greetingIsNotBlank() {
        assertTrue(DashboardViewModel().uiState.value.greeting.isNotBlank())
    }
}
