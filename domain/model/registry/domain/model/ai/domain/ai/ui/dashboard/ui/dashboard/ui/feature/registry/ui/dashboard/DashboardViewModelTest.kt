package com.zelnix.ai.ui.dashboard

import com.zelnix.ai.data.repository.StaticFeatureRepository
import com.zelnix.ai.domain.ai.AiStatusSource
import com.zelnix.ai.domain.model.ai.AiStatus
import com.zelnix.ai.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DashboardViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private fun create(hour: Int = 9, status: AiStatus? = null) =
        DashboardViewModel(StaticFeatureRepository(), AiStatusSource { status }) { hour }

    @Test
    fun countsMatchTheRegistry() {
        val state = create().uiState.value
        assertEquals(44, state.totalFeatures)
        assertEquals(0, state.implementedCount)
        assertEquals(7, state.partialCount)
        assertEquals(2, state.needsSetupCount)
        assertEquals(35, state.plannedCount)
        assertEquals(
            state.totalFeatures,
            state.implementedCount + state.partialCount + state.needsSetupCount + state.plannedCount
        )
    }

    @Test
    fun everyLayoutTileResolvesToAFeature() {
        val state = create().uiState.value
        assertEquals(6, state.sections.size)
        assertEquals(52, state.sections.sumOf { it.tiles.size })
        assertTrue(state.sections.all { section -> section.tiles.all { it.title.isNotBlank() } })
    }

    @Test
    fun greetingFollowsTheHour() {
        assertEquals("Good morning", greetingForHour(8))
        assertEquals("Good afternoon", greetingForHour(13))
        assertEquals("Good evening", greetingForHour(19))
        assertEquals("Hello", greetingForHour(2))
        assertEquals("Hello", greetingForHour(23))
        assertEquals("Good morning", create(8).uiState.value.greeting)
    }

    @Test
    fun aiStatusIsUncheckedUntilRefreshed() {
        val vm = create()
        assertFalse(vm.uiState.value.aiStatusChecked)
        assertNull(vm.uiState.value.aiStatus)
    }

    @Test
    fun refreshPublishesTheRealStatus() {
        val status = AiStatus("OpenAI", "gpt-x", hasKey = true)
        val vm = create(status = status)
        vm.refreshAiStatus()
        assertTrue(vm.uiState.value.aiStatusChecked)
        assertEquals(status, vm.uiState.value.aiStatus)
    }

    @Test
    fun unreadableStatusIsCheckedButNull() {
        val vm = create(status = null)
        vm.refreshAiStatus()
        assertTrue(vm.uiState.value.aiStatusChecked)
        assertNull(vm.uiState.value.aiStatus)
    }
}
