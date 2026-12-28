package com.zelnix.ai.domain.chat

import com.zelnix.ai.domain.ai.AiRouter
import com.zelnix.ai.domain.model.ai.AiError
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiResult
import com.zelnix.ai.domain.model.ai.AiRole
import com.zelnix.ai.domain.model.chat.ChatRole
import com.zelnix.ai.domain.nexora.NexoraIntent
import com.zelnix.ai.testing.FakeAiClient
import com.zelnix.ai.testing.FakeChatRepository
import com.zelnix.ai.testing.FakeSecretStore
import com.zelnix.ai.testing.FakeSettingsRepository
import com.zelnix.ai.testing.okResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatEngineTest {

    private val openAi = FakeAiClient(AiProviderId.OPENAI, okResponse("Hello!", AiProviderId.OPENAI, "gpt-x"))
    private val gemini = FakeAiClient(AiProviderId.GEMINI, okResponse("Gem", AiProviderId.GEMINI))
    private val repo = FakeChatRepository()
    private val secrets = FakeSecretStore(mapOf(AiProviderId.OPENAI.secretKey to "sk-test"))
    private val router = AiRouter(
        listOf(openAi, gemini), secrets, FakeSettingsRepository(), Dispatchers.Unconfined
    )
    private val engine = ChatEngine(repo, router)

    private val serverError = AiResult.Failure(AiError.ServerError(AiProviderId.OPENAI, 500))

    private fun roles(chatId: Long) = repo.messagesOf(chatId).map { it.role }

    @Test
    fun newChatSavesBothMessagesWithProviderAndTitle() {
        val outcome = runBlocking { engine.send(null, "  Plan my day  ") }
        val replied = outcome as ChatOutcome.Replied
        assertEquals("Hello!", replied.routed.response.text)
        assertEquals("Plan my day", runBlocking { repo.getChat(replied.chatId) }?.title)

        val stored = repo.messagesOf(replied.chatId)
        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), stored.map { it.role })
        assertEquals("Plan my day", stored[0].content)
        assertEquals(AiProviderId.OPENAI, stored[1].provider)
        assertEquals("gpt-x", stored[1].model)
    }

    @Test
    fun systemPromptCarriesTheBaseRulesAndTheDetectedIntent() {
        runBlocking { engine.send(null, "Fix this Kotlin bug") }
        val prompt = openAi.lastRequest?.systemPrompt.orEmpty()
        assertTrue(prompt.contains("ZELNIX AI"))
        assertTrue(prompt.contains(NexoraIntent.CODING.guidance))
        assertEquals(AiRole.USER, openAi.lastRequest?.messages?.last()?.role)
    }

    @Test
    fun promptAddonIsIncludedInTheSystemPrompt() {
        val withAddon = ChatEngine(
            repo,
            router,
            PromptAddons { _, userText -> "Saved context for: $userText" }
        )

        runBlocking { withAddon.send(null, "What do you remember?") }

        val prompt = openAi.lastRequest?.systemPrompt.orEmpty()
        assertTrue(prompt.contains("Saved context for: What do you remember?"))
    }

    @Test
    fun failedCallKeepsTheUserMessageAndStoresNoAssistantMessage() {
        openAi.result = serverError
        val failed = runBlocking { engine.send(null, "Hi") } as ChatOutcome.AiFailed
        assertEquals(AiError.ServerError(AiProviderId.OPENAI, 500), failed.error)
        assertEquals(listOf(ChatRole.USER), roles(failed.chatId))

        openAi.result = okResponse("Back again", AiProviderId.OPENAI)
        val retried = runBlocking { engine.regenerate(failed.chatId) }
        assertTrue(retried is ChatOutcome.Replied)
        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), roles(failed.chatId))
    }

    @Test
    fun regenerateReplacesTheLastReply() {
        val first = runBlocking { engine.send(null, "Hi") } as ChatOutcome.Replied
        openAi.result = okResponse("Second answer", AiProviderId.OPENAI)

        val again = runBlocking { engine.regenerate(first.chatId) }
        assertTrue(again is ChatOutcome.Replied)

        val stored = repo.messagesOf(first.chatId)
        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), stored.map { it.role })
        assertEquals("Second answer", stored.last().content)
        assertEquals(1, openAi.lastRequest?.messages?.size)
    }

    @Test
    fun failedRegenerateKeepsTheOldReply() {
        val first = runBlocking { engine.send(null, "Hi") } as ChatOutcome.Replied
        openAi.result = serverError

        val again = runBlocking { engine.regenerate(first.chatId) }
        assertTrue(again is ChatOutcome.AiFailed)
        assertEquals("Hello!", repo.messagesOf(first.chatId).last().content)
        assertEquals(2, repo.messagesOf(first.chatId).size)
    }

    @Test
    fun missingKeyIsReportedAndTheUserMessageIsKept() {
        secrets.map.clear()
        val failed = runBlocking { engine.send(null, "Hi") } as ChatOutcome.AiFailed
        assertEquals(AiError.NotConfigured(AiProviderId.OPENAI), failed.error)
        assertEquals(listOf(ChatRole.USER), roles(failed.chatId))
        assertEquals(0, openAi.calls)
    }

    @Test
    fun blankMessageIsRejectedAndNothingIsCreated() {
        val outcome = runBlocking { engine.send(null, "   ") }
        assertTrue(outcome is ChatOutcome.Rejected)
        assertEquals(0, repo.chatCount)
        assertEquals(0, openAi.calls)
    }

    @Test
    fun failureToSaveTheFirstMessageRemovesTheEmptyChat() {
        repo.failWritesForRole = ChatRole.USER
        val outcome = runBlocking { engine.send(null, "Hi") }
        assertTrue(outcome is ChatOutcome.StorageFailed)
        assertEquals(0, repo.chatCount)
        assertEquals(0, openAi.calls)
    }

    @Test
    fun storageDownAtChatCreationIsReported() {
        repo.failAllWrites = true
        assertTrue(runBlocking { engine.send(null, "Hi") } is ChatOutcome.StorageFailed)
    }

    @Test
    fun replyThatCannotBeSavedIsReturnedButFlaggedAsUnsaved() {
        repo.failWritesForRole = ChatRole.ASSISTANT
        val outcome = runBlocking { engine.send(null, "Hi") } as ChatOutcome.ReplyNotSaved
        assertEquals("Hello!", outcome.routed.response.text)
        assertEquals(listOf(ChatRole.USER), roles(outcome.chatId))
    }

    @Test
    fun regenerateOnAnEmptyChatIsRejected() {
        assertTrue(runBlocking { engine.regenerate(999) } is ChatOutcome.Rejected)
    }
}
