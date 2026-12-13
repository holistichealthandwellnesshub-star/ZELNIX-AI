package com.zelnix.ai.domain.chat

import com.zelnix.ai.domain.ai.AiRouter
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.testing.FakeAiClient
import com.zelnix.ai.testing.FakeChatRepository
import com.zelnix.ai.testing.FakeSecretStore
import com.zelnix.ai.testing.FakeSettingsRepository
import com.zelnix.ai.testing.okResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatEngineAddonsTest {

    private val openAi = FakeAiClient(AiProviderId.OPENAI, okResponse("Hello!", AiProviderId.OPENAI, "gpt-x"))
    private val repo = FakeChatRepository()
    private val router = AiRouter(
        listOf(openAi, FakeAiClient(AiProviderId.GEMINI, okResponse("x", AiProviderId.GEMINI))),
        FakeSecretStore(mapOf(AiProviderId.OPENAI.secretKey to "sk-test")),
        FakeSettingsRepository(),
        Dispatchers.Unconfined
    )

    private fun engine(addons: PromptAddons?) = ChatEngine(repo, router, addons = addons)

    private fun systemPrompt() = openAi.lastRequest?.systemPrompt.orEmpty()

    @Test
    fun theAddonTextComesAfterTheBasePrompt() {
        runBlocking { engine { _, _ -> "SAVED NOTES HERE" }.send(null, "Hi") }

        val prompt = systemPrompt()
        assertTrue(prompt.contains("ZELNIX AI"))
        assertTrue(prompt.endsWith("SAVED NOTES HERE"))
        assertTrue(prompt.indexOf("ZELNIX AI") < prompt.indexOf("SAVED NOTES HERE"))
    }

    @Test
    fun theAddonReceivesTheChatIdAndTheUsersWords() {
        var seenChat: Long? = null
        var seenText: String? = null
        val outcome = runBlocking {
            engine { chatId, text ->
                seenChat = chatId
                seenText = text
                null
            }.send(null, "  What is Kotlin  ")
        }

        assertEquals((outcome as ChatOutcome.Replied).chatId, seenChat)
        assertEquals("What is Kotlin", seenText)
    }

    @Test
    fun nullAndBlankAddonsChangeNothing() {
        runBlocking { engine(null).send(null, "Hi") }
        val base = systemPrompt()

        runBlocking { engine { _, _ -> null }.send(null, "Hi") }
        assertEquals(base, systemPrompt())

        runBlocking { engine { _, _ -> "   " }.send(null, "Hi") }
        assertEquals(base, systemPrompt())
    }

    @Test
    fun aFailingAddonNeverBreaksTheChat() {
        val outcome = runBlocking { engine { _, _ -> error("memory exploded") }.send(null, "Hi") }

        assertTrue(outcome is ChatOutcome.Replied)
        assertFalse(systemPrompt().contains("exploded"))
        assertTrue(systemPrompt().contains("ZELNIX AI"))
    }

    @Test
    fun theAddonRunsAgainOnRegenerate() {
        var calls = 0
        val engine = engine { _, _ ->
            calls++
            "NOTE $calls"
        }
        val first = runBlocking { engine.send(null, "Hi") } as ChatOutcome.Replied

        runBlocking { engine.regenerate(first.chatId) }

        assertEquals(2, calls)
        assertTrue(systemPrompt().endsWith("NOTE 2"))
    }
}
