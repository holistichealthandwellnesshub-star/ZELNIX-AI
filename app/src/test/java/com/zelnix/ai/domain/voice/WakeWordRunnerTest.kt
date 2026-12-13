package com.zelnix.ai.domain.voice

import com.zelnix.ai.domain.ai.AiRouter
import com.zelnix.ai.domain.chat.ChatEngine
import com.zelnix.ai.domain.model.ai.AiProviderId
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
import com.zelnix.ai.testing.FakeWakeSettingsRepository
import com.zelnix.ai.testing.okResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WakeWordRunnerTest {

    private val stt = FakeSpeechToText()
    private val tts = FakeTts()
    private val repo = FakeChatRepository()
    private val permissions = FakePermissionChecker()

    private val engine = ChatEngine(
        repo,
        AiRouter(
            listOf(
                FakeAiClient(AiProviderId.OPENAI, okResponse("Hello there!", AiProviderId.OPENAI, "gpt-x")),
                FakeAiClient(AiProviderId.GEMINI, okResponse("x", AiProviderId.GEMINI))
            ),
            FakeSecretStore(mapOf(AiProviderId.OPENAI.secretKey to "sk-test")),
            FakeSettingsRepository(),
            Dispatchers.Unconfined
        )
    )

    private val conversation = VoiceConversation(
        stt = stt,
        output = SpeechOutput(
            settings = FakeVoiceSettingsRepository(),
            secrets = FakeSecretStore(),
            cloud = FakeCloudSpeech(),
            player = FakeAudioPlayer(),
            tts = tts,
            focus = FakeAudioFocus(),
            ioDispatcher = Dispatchers.Unconfined
        ),
        engine = engine,
        settings = FakeVoiceSettingsRepository(),
        permissions = permissions,
        postSpeechPauseMs = 0
    )

    private val listener = WakeWordListener(
        stt = stt,
        voiceSettings = FakeVoiceSettingsRepository(),
        wakeSettings = FakeWakeSettingsRepository(),
        permissions = permissions,
        idleDelayMs = 500,
        maxConsecutiveFailures = 3
    )

    private fun runner(maxRunMillis: Long = WakeWordRunner.DEFAULT_MAX_RUN_MILLIS) =
        WakeWordRunner(listener, conversation, maxRunMillis)

    private fun heard(text: String) = VoiceResult.Success(text)

    @Test
    fun wakePhraseWithACommandRunsAConversationThenGoesBackToWaiting() = runTest {
        stt.script.add(heard("hello"))
        stt.script.add(heard("hey zelnix what is up"))
        stt.script.add(VoiceResult.Failure(VoiceError.NoSpeech))
        stt.defaultResult = VoiceResult.Failure(VoiceError.RecognizerUnavailable)
        val runner = runner()

        runner.run()

        val messages = repo.messagesOf(conversation.chatId.value!!)
        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), messages.map { it.role })
        assertEquals("what is up", messages.first().content)
        assertEquals("Hello there!", tts.spoken.single().text)
        assertEquals(4, stt.listens)

        val status = runner.status.value
        assertEquals(WakeRunnerStatus.Phase.STOPPED, status.phase)
        assertEquals(VoiceError.RecognizerUnavailable, status.stopError)
    }

    @Test
    fun wakePhraseAloneThenListensForTheCommand() = runTest {
        stt.script.add(heard("hey zelnix"))
        stt.script.add(heard("what time is it"))
        stt.script.add(VoiceResult.Failure(VoiceError.NoSpeech))
        stt.defaultResult = VoiceResult.Failure(VoiceError.RecognizerUnavailable)

        runner().run()

        assertEquals("what time is it", repo.messagesOf(conversation.chatId.value!!).first().content)
    }

    @Test
    fun itStopsByItselfAfterTheTimeLimitAndSaysWhy() = runTest {
        stt.defaultResult = VoiceResult.Failure(VoiceError.NoSpeech)
        val runner = runner(maxRunMillis = 10_000)

        runner.run()

        val status = runner.status.value
        assertEquals(WakeRunnerStatus.Phase.STOPPED, status.phase)
        assertNull(status.stopError)
        assertTrue(status.message!!.contains("automatically"))
        assertTrue(status.message!!.contains("10 seconds"))
    }

    @Test
    fun missingMicrophonePermissionStopsItWithThatError() = runTest {
        permissions.granted = emptySet()
        val runner = runner()

        runner.run()

        assertEquals(VoiceError.PermissionDenied, runner.status.value.stopError)
        assertEquals(0, stt.listens)
    }

    @Test
    fun cancellingStopsItAndReportsStopped() = runTest {
        stt.defaultResult = VoiceResult.Failure(VoiceError.NoSpeech)
        val runner = runner()

        val job = launch { runner.run() }
        runCurrent()
        assertEquals(WakeRunnerStatus.Phase.WAITING, runner.status.value.phase)

        job.cancelAndJoin()
        assertEquals(WakeRunnerStatus.Phase.STOPPED, runner.status.value.phase)
        assertEquals("Stopped.", runner.status.value.message)
    }

    @Test
    fun aSecondRunWhileOneIsActiveDoesNothing() = runTest {
        stt.defaultResult = VoiceResult.Failure(VoiceError.NoSpeech)
        val runner = runner()

        val job = launch { runner.run() }
        runCurrent()

        runner.run()
        assertEquals(WakeRunnerStatus.Phase.WAITING, runner.status.value.phase)

        job.cancelAndJoin()
    }

    @Test
    fun startFailuresAreReported() {
        val runner = runner()
        runner.markStartFailed("Android said no.")
        assertEquals("Android said no.", runner.status.value.message)
        assertEquals(WakeRunnerStatus.Phase.STOPPED, runner.status.value.phase)
    }

    @Test
    fun durationWording() {
        assertEquals("2 hours", describeDuration(WakeWordRunner.DEFAULT_MAX_RUN_MILLIS))
        assertEquals("1 hour", describeDuration(60 * 60 * 1000L))
        assertEquals("1 minute", describeDuration(60_000L))
        assertEquals("90 minutes", describeDuration(90 * 60_000L))
        assertEquals("10 seconds", describeDuration(10_000L))
    }
}
