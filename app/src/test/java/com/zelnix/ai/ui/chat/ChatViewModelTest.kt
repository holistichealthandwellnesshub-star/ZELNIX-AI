package com.zelnix.ai.ui.chat

import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.domain.ai.AiRouter
import com.zelnix.ai.domain.chat.ChatEngine
import com.zelnix.ai.domain.model.ai.AiError
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiResult
import com.zelnix.ai.domain.model.ai.AiSettings
import com.zelnix.ai.domain.model.chat.ChatRole
import com.zelnix.ai.testing.FakeAiClient
import com.zelnix.ai.testing.FakeChatRepository
import com.zelnix.ai.testing.FakeSecretStore
import com.zelnix.ai.testing.FakeSettingsRepository
import com.zelnix.ai.testing.MainDispatcherRule
import com.zelnix.ai.testing.okResponse
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ChatViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val openAi = FakeAiClient(AiProviderId.OPENAI, okResponse("Hello!", AiProviderId.OPENAI, "gpt-x"))
    private val gemini = FakeAiClient(AiProviderId.GEMINI, okResponse("From Gemini", AiProviderId.GEMINI, "gem-x"))
    private val repo = FakeChatRepository()
    private val serverError = AiResult.Failure(AiError.ServerError(AiProviderId.OPENAI, 503))

    private val bothKeys = mapOf(
        AiProviderId.OPENAI.secretKey to "sk-test",
        AiProviderId.GEMINI.secretKey to "g-key"
    )

    private fun vm(
        keys: Map<String, String> = mapOf(AiProviderId.OPENAI.secretKey to "sk-test"),
        settings: AiSettings = AiSettings()
    ): ChatViewModel {
        val settingsRepo = FakeSettingsRepository(settings)
        val router = AiRouter(
            listOf(openAi, gemini), FakeSecretStore(keys), settingsRepo, Dispatchers.Unconfined
        )
        return ChatViewModel(null, repo, ChatEngine(repo, router), router, settingsRepo)
    }

    private fun ChatViewModel.say(text: String) {
        setDraft(text)
        send()
    }

    @Test
    fun sendingCreatesAChatAndShowsBothMessages() {
        val vm = vm()
        vm.say("Plan my day")
        val state = vm.uiState.value
        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), state.messages.map { it.role })
        assertEquals("", state.draft)
        assertFalse(state.sending)
        assertNotNull(state.chatId)
        assertEquals("Plan my day", state.title)
        assertNull(state.error)
        assertEquals(AiProviderId.OPENAI, state.messages.last().provider)
    }

    @Test
    fun blankDraftDoesNothing() {
        val vm = vm()
        vm.say("   ")
        assertEquals(0, repo.chatCount)
        assertEquals(0, openAi.calls)
    }

    @Test
    fun failedCallShowsTheErrorAndTryAgainRecovers() {
        openAi.result = serverError
        val vm = vm()
        vm.say("Hi")

        val failed = vm.uiState.value
        assertEquals(AiError.ServerError(AiProviderId.OPENAI, 503), failed.error)
        assertTrue(failed.awaitingReply)
        assertEquals(listOf(ChatRole.USER), failed.messages.map { it.role })

        openAi.result = okResponse("Recovered", AiProviderId.OPENAI)
        vm.regenerate()

        val recovered = vm.uiState.value
        assertNull(recovered.error)
        assertFalse(recovered.awaitingReply)
        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), recovered.messages.map { it.role })
        assertEquals("Recovered", recovered.messages.last().content)
    }

    @Test
    fun missingKeyIsReportedAndTheProviderBannerIsShown() {
        val vm = vm(keys = emptyMap())
        assertEquals(false, vm.uiState.value.providerReady)
        vm.say("Hi")
        assertEquals(AiError.NotConfigured(AiProviderId.OPENAI), vm.uiState.value.error)
        assertEquals(0, openAi.calls)
    }

    @Test
    fun fallbackReplyIsLabelledWithBothProviders() {
        openAi.result = serverError
        val vm = vm(keys = bothKeys, settings = AiSettings(fallbackEnabled = true))
        vm.say("Hi")

        val state = vm.uiState.value
        assertEquals(AiProviderId.GEMINI, state.messages.last().provider)
        val notice = state.notice!!
        assertEquals(MessageKind.WARNING, notice.kind)
        assertTrue(notice.text.contains("Google Gemini"))
        assertTrue(notice.text.contains("OpenAI"))
    }

    @Test
    fun storageFailureRestoresTheDraft() {
        repo.failWritesForRole = ChatRole.USER
        val vm = vm()
        vm.say("Keep my words")
        val state = vm.uiState.value
        assertEquals("Keep my words", state.draft)
        assertEquals(MessageKind.ERROR, state.notice?.kind)
        assertTrue(state.messages.isEmpty())
        assertEquals(0, openAi.calls)
    }

    @Test
    fun replyThatCannotBeSavedIsShownAsUnsaved() {
        repo.failWritesForRole = ChatRole.ASSISTANT
        val vm = vm()
        vm.say("Hi")
        val state = vm.uiState.value
        assertEquals("Hello!", state.unsavedReply?.text)
        assertEquals(MessageKind.WARNING, state.notice?.kind)
        assertEquals(listOf(ChatRole.USER), state.messages.map { it.role })
    }

    @Test
    fun activeProviderLabelNamesProviderAndModel() {
        val state = vm().uiState.value
        assertEquals(
            "${AiProviderId.OPENAI.displayName} · ${AiProviderId.OPENAI.suggestedModel}",
            state.activeProvider
        )
        assertEquals(true, state.providerReady)
    }
}
