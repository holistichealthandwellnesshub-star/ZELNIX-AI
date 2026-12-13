package com.zelnix.ai.ui.wake

import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.domain.voice.WakeRunnerStatus
import com.zelnix.ai.service.WakeStart
import com.zelnix.ai.testing.FakePermissionChecker
import com.zelnix.ai.testing.FakeWakeServiceControl
import com.zelnix.ai.testing.FakeWakeSettingsRepository
import com.zelnix.ai.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WakeWordViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val status = MutableStateFlow(WakeRunnerStatus())
    private val control = FakeWakeServiceControl()
    private val permissions = FakePermissionChecker()

    private fun vm() = WakeWordViewModel(FakeWakeSettingsRepository(), status, control, permissions)

    @Test
    fun missingPermissionsPreventAStartAndAreListed() {
        permissions.granted = setOf(AppPermission.MICROPHONE)
        val vm = vm()
        assertEquals(listOf(AppPermission.NOTIFICATIONS), vm.uiState.value.missingPermissions)

        vm.start()

        assertEquals(0, control.starts)
        assertEquals(MessageKind.WARNING, vm.uiState.value.notice?.kind)
        assertTrue(vm.uiState.value.notice!!.text.contains("notifications"))
    }

    @Test
    fun aStartIsRequestedWhenEverythingIsAllowed() {
        val vm = vm()

        vm.start()

        assertEquals(1, control.starts)
        assertTrue(vm.uiState.value.starting)
        assertEquals(MessageKind.INFO, vm.uiState.value.notice?.kind)
    }

    @Test
    fun theStatusChangeEndsTheStartingState() {
        val vm = vm()
        vm.start()

        status.value = WakeRunnerStatus(WakeRunnerStatus.Phase.WAITING)

        assertFalse(vm.uiState.value.starting)
        assertTrue(vm.uiState.value.active)
    }

    @Test
    fun androidRefusingTheStartIsShown() {
        control.startResult = WakeStart.NotAllowed("Open the app and try again.")
        val vm = vm()

        vm.start()

        assertEquals(MessageKind.ERROR, vm.uiState.value.notice?.kind)
        assertEquals("Open the app and try again.", vm.uiState.value.notice?.text)
        assertFalse(vm.uiState.value.starting)
    }

    @Test
    fun startingWhileAlreadyListeningDoesNothing() {
        status.value = WakeRunnerStatus(WakeRunnerStatus.Phase.WAITING)
        vm().start()
        assertEquals(0, control.starts)
    }

    @Test
    fun stoppingStopsTheService() {
        val vm = vm()
        vm.stop()
        assertEquals(1, control.stops)
        assertEquals("Listening stopped.", vm.uiState.value.notice?.text)
    }

    @Test
    fun phrasesCanBeAddedAndRemoved() {
        val vm = vm()
        vm.setPhraseInput("Hello Computer")
        vm.addPhrase()

        assertEquals(listOf("hello computer"), vm.uiState.value.customPhrases)
        assertEquals("", vm.uiState.value.phraseInput)
        assertTrue("hello computer" in vm.uiState.value.activePhrases)
        assertTrue("hey zelnix" in vm.uiState.value.activePhrases)

        vm.removePhrase("hello computer")
        assertTrue(vm.uiState.value.customPhrases.isEmpty())
    }

    @Test
    fun anInvalidPhraseIsRejectedWithAMessage() {
        val vm = vm()
        vm.setPhraseInput("ab")
        vm.addPhrase()

        assertEquals(MessageKind.ERROR, vm.uiState.value.notice?.kind)
        assertTrue(vm.uiState.value.customPhrases.isEmpty())
        assertEquals("ab", vm.uiState.value.phraseInput)
    }
}
