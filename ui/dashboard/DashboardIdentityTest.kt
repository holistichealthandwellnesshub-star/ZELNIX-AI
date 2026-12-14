package com.zelnix.ai.ui.dashboard

import com.zelnix.ai.data.repository.StaticFeatureRepository
import com.zelnix.ai.domain.ai.AiStatusSource
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DashboardIdentityTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    @Test
    fun theGreetingUsesTheNameOnlyWhenThereIsOne() {
        assertEquals("Good morning", greetingWithName("Good morning", ""))
        assertEquals("Good morning", greetingWithName("Good morning", "   "))
        assertEquals("Good morning, Asha", greetingWithName("Good morning", "  Asha "))
    }

    @Test
    fun theIdentityFollowsTheProfileAndName() {
        val identity = MutableStateFlow(DashboardIdentity(ProfileId.OWNER, "Asha"))
        val vm = DashboardViewModel(StaticFeatureRepository(), AiStatusSource { null }, identity) { 9 }
        assertEquals(DashboardIdentity(ProfileId.OWNER, "Asha"), vm.uiState.value.identity)

        identity.value = DashboardIdentity(ProfileId.GUEST, "")

        assertEquals(DashboardIdentity(ProfileId.GUEST, ""), vm.uiState.value.identity)
    }

    @Test
    fun withoutAnIdentityTheDashboardStillWorks() {
        val vm = DashboardViewModel(StaticFeatureRepository(), AiStatusSource { null }) { 9 }
        assertEquals(DashboardIdentity(), vm.uiState.value.identity)
        assertEquals("Good morning", vm.uiState.value.greeting)
    }
}
