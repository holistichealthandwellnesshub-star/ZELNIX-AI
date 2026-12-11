package com.zelnix.ai.ui.aisettings

import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.domain.ai.AiRouter
import com.zelnix.ai.domain.model.ai.AiError
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiResult
import com.zelnix.ai.testing.FakeAiClient
import com.zelnix.ai.testing.FakeSecretStore
import com.zelnix.ai.testing.FakeSettingsRepository
import com.zelnix.ai.testing.MainDispatcherRule
import com.zelnix.ai.testing.okResponse
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AiSettingsViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val openAi = FakeAiClient(AiProviderId.OPENAI, okResponse("OK", AiProviderId.OPENAI, "gpt-x"))
    private val gemini = FakeAiClient(AiProviderId.GEMINI, okResponse("OK", AiProviderId.GEMINI))
    private val secrets = FakeSecretStore()
    private val settingsRepo = FakeSettingsRepository()

    private fun vm(keys: Map<String, String> = emptyMap()): AiSettingsViewModel {
        secrets.map.putAll(keys)
        val router = AiRouter(listOf(openAi, gemini), secrets, settingsRepo, Dispatchers.Unconfined)
        return AiSettingsViewModel(router, settingsRepo, secrets, Dispatchers.Unconfined)
    }

    private fun AiSettingsViewModel.openAiState() =
        uiState.value.providers.first { it.provider == AiProviderId.OPENAI }

    private val openAiKey = mapOf(AiProviderId.OPENAI.secretKey to "sk-test")

    @Test
    fun startsWithNoKeysAndSuggestedModels() {
        val state = vm().uiState.value
        assertEquals(2, state.providers.size)
        assertTrue(state.providers.none { it.hasKey })
        assertEquals(
            AiProviderId.OPENAI.suggestedModel,
            state.providers.first { it.provider == AiProviderId.OPENAI }.modelText
        )
    }

    @Test
    fun preExistingKeyIsShownAsSaved() {
        assertTrue(vm(openAiKey).openAiState().hasKey)
    }

    @Test
    fun savingAKeyStoresItAndClearsTheInput() {
        val vm = vm()
        vm.setKeyInput(AiProviderId.OPENAI, "  sk-abc  ")
        vm.saveKey(AiProviderId.OPENAI)
        val ui = vm.openAiState()
        assertEquals("sk-abc", secrets.map[AiProviderId.OPENAI.secretKey])
        assertTrue(ui.hasKey)
        assertEquals("", ui.keyInput)
        assertEquals(MessageKind.SUCCESS, ui.message?.kind)
        assertFalse(ui.message!!.text.contains("sk-abc"))
    }

    @Test
    fun blankAndMalformedKeysAreRejectedWithoutStoring() {
        val vm = vm()
        vm.saveKey(AiProviderId.OPENAI)
        assertEquals(MessageKind.WARNING, vm.openAiState().message?.kind)

        vm.setKeyInput(AiProviderId.OPENAI, "has space")
        vm.saveKey(AiProviderId.OPENAI)
        assertEquals(MessageKind.ERROR, vm.openAiState().message?.kind)
        assertTrue(secrets.map.isEmpty())
    }

    @Test
    fun deletingAKeyRemovesItEverywhere() {
        val vm = vm(openAiKey)
        vm.deleteKey(AiProviderId.OPENAI)
        assertFalse(vm.openAiState().hasKey)
        assertTrue(secrets.map.isEmpty())
    }

    @Test
    fun checkKeyListsModelsAndDoesNotClaimTheModelWorks() {
        val vm = vm(openAiKey)
        vm.checkKey(AiProviderId.OPENAI)
        val ui = vm.openAiState()
        assertEquals(listOf("model-a"), ui.models)
        assertEquals(MessageKind.SUCCESS, ui.message?.kind)
        assertTrue(ui.message!!.text.contains("not that your chosen model name does"))
    }

    @Test
    fun checkKeyWithoutAKeyMakesNoCall() {
        val vm = vm()
        vm.checkKey(AiProviderId.OPENAI)
        assertEquals(MessageKind.WARNING, vm.openAiState().message?.kind)
        assertEquals(0, openAi.calls)
    }

    @Test
    fun testModelReportsTheRealReply() {
        val vm = vm(openAiKey)
        vm.testModel(AiProviderId.OPENAI)
        val message = vm.openAiState().message!!
        assertEquals(MessageKind.SUCCESS, message.kind)
        assertTrue(message.text.contains("gpt-x"))
        assertTrue(message.text.contains("OK"))
        assertEquals(1, openAi.calls)
    }

    @Test
    fun testModelFailureShowsTheTypedError() {
        openAi.result = AiResult.Failure(AiError.RateLimited(AiProviderId.OPENAI))
        val vm = vm(openAiKey)
        vm.testModel(AiProviderId.OPENAI)
        val message = vm.openAiState().message!!
        assertEquals(MessageKind.ERROR, message.kind)
        assertEquals(AiError.RateLimited(AiProviderId.OPENAI).userMessage, message.text)
    }

    @Test
    fun testModelIsBlockedWhileTheModelFieldHasUnsavedEdits() {
        val vm = vm(openAiKey)
        vm.setModelInput(AiProviderId.OPENAI, "something-else")
        assertTrue(vm.openAiState().modelDirty)
        vm.testModel(AiProviderId.OPENAI)
        assertEquals(0, openAi.calls)
        assertTrue(vm.openAiState().message!!.text.contains("Save the model name"))
    }

    @Test
    fun savingTheModelPersistsItAndClearsTheDirtyFlag() {
        val vm = vm()
        vm.setModelInput(AiProviderId.OPENAI, "my-model")
        vm.saveModel(AiProviderId.OPENAI)
        val ui = vm.openAiState()
        assertNull(ui.modelInput)
        assertFalse(ui.modelDirty)
        assertEquals("my-model", ui.savedModel)
    }

    @Test
    fun selectingProviderAndFallbackUpdateTheState() {
        val vm = vm()
        vm.selectProvider(AiProviderId.GEMINI)
        vm.setFallbackEnabled(true)
        assertEquals(AiProviderId.GEMINI, vm.uiState.value.selected)
        assertTrue(vm.uiState.value.fallbackEnabled)
    }
}
