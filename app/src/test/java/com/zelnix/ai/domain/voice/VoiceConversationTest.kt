package com.zelnix.ai.domain.voice

import com.zelnix.ai.domain.ai.AiRouter
import com.zelnix.ai.domain.chat.ChatEngine
import com.zelnix.ai.domain.model.ai.AiError
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiResult
import com.zelnix.ai.domain.model.chat.ChatRole
import com.zelnix.ai.testing.FakeAiClient
import com.zelnix.ai.testing.FakeAudioFocus
import com.zelnix.ai.testing.FakeAudioPlayer
import com.zelnix.ai.testing.FakeChatRepository
import com.zelnix.ai.testing.FakeCloudSpeech
import com.zelnix.ai.testing.FakePermissionChecker
import com.zelnix.ai.testing.FakeSecretStore
import com.zelnix.ai.testing.FakeSettingsRepository
import com.zelnix.ai.testing.FakeSpeechToText
import com.zelnix.ai.testing.FakeTts
import com.zelnix.ai.testing.FakeVoiceSettingsRepository
import com.zelnix.ai.testing.HookedTts
import com.zelnix.ai.testing.okResponse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceConversationTest {

    private val stt = FakeSpeechToText()
    private val tts = FakeTts()
    private val permissions = FakePermissionChecker()
    private val openAi = FakeAiClient(
        AiProviderId.OPENAI,
        okResponse("Hello there!", AiProviderId.OPENAI, "gpt-x")
    )
    private val repo = FakeChatRepository()

    private val engine = ChatEngine(
        repo,
        AiRouter(
            listOf(openAi, FakeAiClient(AiProviderId.GEMINI, okResponse("x", AiProviderId.GEMINI))),
            FakeSecretStore(mapOf(AiProviderId.OPENAI.secretKey to "sk-test")),
            FakeSettingsRepository(),
            Dispatchers.Unconfined
        )
    )

    private fun output(speaker: TextToSpeechPort) = SpeechOutput(
        settings = FakeVoiceSettingsRepository(),
        secrets = FakeSecretStore(),
        cloud = FakeCloudSpeech(),
        player = FakeAudioPlayer(),
        tts = speaker,
        focus = FakeAudioFocus(),
        ioDispatcher = Dispatchers.Unconfined
    )

    private fun conversation(speaker: TextToSpeechPort = tts) = VoiceConversation(
        stt = stt,
        output = output(speaker),
        engine = engine,
        settings = FakeVoiceSettingsRepository(),
        permissions = permissions,
        postSpeechPauseMs = 0
    )

    private fun heard(text: String) = VoiceResult.Success(text)

    private fun roles(conv: VoiceConversation) =
        repo.messagesOf(conv.chatId.value!!).map { it.role }

    @Test
    fun aFullTurnListensAsksAndSpeaks() {
        val conv = conversation()
        stt.script.add(heard("What is Kotlin"))

        val outcome = runBlocking { conv.turn() } as TurnOutcome.Completed

        assertEquals("What is Kotlin", outcome.heard)
        assertEquals("Hello there!", outcome.routed.response.text)
        assertTrue(outcome.saved)
        assertEquals(VoiceProviderId.ANDROID_TTS, outcome.spoken.provider)
        assertEquals("Hello there!", tts.spoken.single().text)
        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), roles(conv))
        assertEquals(VoiceState.IDLE, conv.state.value)
        assertEquals("What is Kotlin", conv.lastHeard.value)
    }

    @Test
    fun missingMicrophonePermissionFailsBeforeListening() {
        permissions.granted = emptySet()
        val conv = conversation()

        val outcome = runBlocking { conv.turn() }

        assertEquals(TurnOutcome.ListenFailed(VoiceError.PermissionDenied), outcome)
        assertEquals(0, stt.listens)
        assertEquals(VoiceState.ERROR, conv.state.value)
    }

    @Test
    fun silenceIsNotAnErrorState() {
        val conv = conversation()
        stt.script.add(VoiceResult.Failure(VoiceError.NoSpeech))

        val outcome = runBlocking { conv.turn() }

        assertEquals(TurnOutcome.ListenFailed(VoiceError.NoSpeech), outcome)
        assertEquals(VoiceState.IDLE, conv.state.value)
        assertNull(conv.error.value)
    }

    @Test
    fun otherListeningFailuresShowTheError() {
        val conv = conversation()
        stt.script.add(VoiceResult.Failure(VoiceError.NetworkUnavailable))

        runBlocking { conv.turn() }

        assertEquals(VoiceState.ERROR, conv.state.value)
        assertEquals(VoiceError.NetworkUnavailable, conv.error.value)
    }

    @Test
    fun anAiFailureKeepsTheQuestionAndSpeaksNothing() {
        openAi.result = AiResult.Failure(AiError.ServerError(AiProviderId.OPENAI, 503))
        val conv = conversation()
        stt.script.add(heard("Hi"))

        val outcome = runBlocking { conv.turn() } as TurnOutcome.AiFailed

        assertEquals(AiError.ServerError(AiProviderId.OPENAI, 503), outcome.error)
        assertEquals(listOf(ChatRole.USER), roles(conv))
        assertTrue(tts.spoken.isEmpty())
        assertEquals(VoiceState.ERROR, conv.state.value)
        assertTrue(conv.error.value is AssistantFailed)
    }

    @Test
    fun aReplyThatCannotBeSpokenIsStillInTheChat() {
        tts.result = VoiceResult.Failure(VoiceError.TtsFailed)
        val conv = conversation()
        stt.script.add(heard("Hi"))

        val outcome = runBlocking { conv.turn() } as TurnOutcome.SpeechFailed

        assertEquals(VoiceError.TtsFailed, outcome.error)
        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), roles(conv))
        assertEquals(VoiceState.ERROR, conv.state.value)
    }

    @Test
    fun initialTextSkipsListening() {
        val conv = conversation()

        val outcome = runBlocking { conv.turn("  Open the weather  ") }

        assertTrue(outcome is TurnOutcome.Completed)
        assertEquals(0, stt.listens)
        assertEquals("Open the weather", repo.messagesOf(conv.chatId.value!!).first().content)
    }

    @Test
    fun blankInitialTextCreatesNoChat() {
        val conv = conversation()
        assertEquals(TurnOutcome.ListenFailed(VoiceError.NoMatch), runBlocking { conv.turn("   ") })
        assertEquals(0, repo.chatCount)
        assertEquals(VoiceState.IDLE, conv.state.value)
    }

    @Test
    fun spokenTextHasMarkdownRemoved() {
        openAi.result = okResponse("**Bold** and `code`", AiProviderId.OPENAI)
        val conv = conversation()
        stt.script.add(heard("Hi"))

        runBlocking { conv.turn() }

        assertEquals("Bold and code.", tts.spoken.single().text)
        assertEquals("**Bold** and `code`", repo.messagesOf(conv.chatId.value!!).last().content)
    }

    @Test
    fun aUserInterruptEndsTheTurnAsInterrupted() {
        lateinit var conv: VoiceConversation
        val hooked = HookedTts {
            conv.interrupt()
            VoiceResult.Failure(VoiceError.Interrupted)
        }
        conv = conversation(hooked)
        stt.script.add(heard("Tell me a story"))

        val outcome = runBlocking { conv.turn() }

        assertEquals(TurnOutcome.Interrupted("Tell me a story"), outcome)
        assertEquals(VoiceState.INTERRUPTED, conv.state.value)
        assertTrue(hooked.stopCalls >= 1)
    }

    @Test
    fun speechStoppedForAnotherReasonEndsTheTurnQuietly() {
        val hooked = HookedTts { VoiceResult.Failure(VoiceError.Interrupted) }
        val conv = conversation(hooked)
        stt.script.add(heard("Hi"))

        assertEquals(TurnOutcome.Stopped, runBlocking { conv.turn() })
        assertEquals(VoiceState.IDLE, conv.state.value)
    }

    @Test
    fun interruptDoesNothingWhenNotSpeaking() {
        val conv = conversation()
        conv.interrupt()
        assertEquals(VoiceState.IDLE, conv.state.value)
    }

    @Test
    fun aSecondTurnWhileOneRunsIsBusy() = runBlocking {
        val conv = conversation()
        val gate = CompletableDeferred<Unit>()
        stt.onListen = { gate.await() }
        stt.script.add(heard("first"))

        val first = async { conv.turn() }
        yield()

        assertTrue(conv.isBusy)
        assertEquals(TurnOutcome.Busy, conv.turn())

        gate.complete(Unit)
        assertTrue(first.await() is TurnOutcome.Completed)
        assertEquals(false, conv.isBusy)
    }

    @Test
    fun cancellingStopsTheMicrophoneAndAllowsTheNextTurn() = runBlocking {
        val conv = conversation()
        stt.onListen = { awaitCancellation() }

        val job = launch { conv.turn() }
        yield()
        assertEquals(VoiceState.LISTENING, conv.state.value)

        job.cancelAndJoin()
        assertEquals(VoiceState.IDLE, conv.state.value)
        assertEquals(false, conv.isBusy)

        stt.onListen = {}
        stt.script.add(heard("again"))
        assertTrue(conv.turn() is TurnOutcome.Completed)
    }

    @Test
    fun continuousModeKeepsTheSameChatAndEndsAfterSilence() {
        val conv = conversation()
        stt.script.add(heard("one"))
        stt.script.add(heard("two"))

        val last = runBlocking { conv.runContinuous(maxIdleTurns = 2) }

        assertEquals(TurnOutcome.ListenFailed(VoiceError.NoSpeech), last)
        assertEquals(4, stt.listens)
        assertEquals(
            listOf(ChatRole.USER, ChatRole.ASSISTANT, ChatRole.USER, ChatRole.ASSISTANT),
            roles(conv)
        )
        assertEquals(1, repo.chatCount)
    }

    @Test
    fun continuousModeStopsOnAnAiFailure() {
        openAi.result = AiResult.Failure(AiError.Timeout)
        val conv = conversation()
        stt.script.add(heard("Hi"))

        val last = runBlocking { conv.runContinuous() }

        assertTrue(last is TurnOutcome.AiFailed)
        assertEquals(1, stt.listens)
    }

    @Test
    fun continuousModeListensAgainAfterABargeIn() {
        var calls = 0
        lateinit var conv: VoiceConversation
        val hooked = HookedTts {
            if (calls++ == 0) {
                conv.interrupt()
                VoiceResult.Failure(VoiceError.Interrupted)
            } else {
                VoiceResult.Success(Unit)
            }
        }
        conv = conversation(hooked)
        stt.script.add(heard("a"))
        stt.script.add(heard("b"))

        val last = runBlocking { conv.runContinuous(maxIdleTurns = 1) }

        assertEquals(TurnOutcome.ListenFailed(VoiceError.NoSpeech), last)
        assertEquals(3, stt.listens)
        assertEquals(2, hooked.spoken.size)
    }

    @Test
    fun continuousModeUsesInitialTextOnlyForTheFirstTurn() {
        val conv = conversation()

        runBlocking { conv.runContinuous(maxIdleTurns = 1, initialText = "Hi") }

        assertEquals(1, stt.listens)
        assertEquals("Hi", repo.messagesOf(conv.chatId.value!!).first().content)
    }

    @Test
    fun useChatAndNewChat() {
        val conv = conversation()
        stt.script.add(heard("Hi"))
        runBlocking { conv.turn() }
        assertTrue(conv.chatId.value != null)

        assertTrue(conv.useChat(null))
        assertNull(conv.chatId.value)
        assertTrue(conv.useChat(42L))
        assertEquals(42L, conv.chatId.value)
    }
}
