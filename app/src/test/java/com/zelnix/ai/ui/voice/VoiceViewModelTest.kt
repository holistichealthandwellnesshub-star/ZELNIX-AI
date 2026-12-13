package com.zelnix.ai.ui.voice

import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.domain.ai.AiRouter
import com.zelnix.ai.domain.chat.ChatEngine
import com.zelnix.ai.domain.model.ai.AiError
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiResult
import com.zelnix.ai.domain.model.chat.ChatRole
import com.zelnix.ai.domain.voice.SpeechOutput
import com.zelnix.ai.domain.voice.VoiceConversation
import com.zelnix.ai.domain.voice.VoiceError
import com.zelnix.ai.domain.voice.VoiceProviderId
import com.zelnix.ai.domain.voice.VoiceResult
import com.zelnix.ai.domain.voice.VoiceSettings
import com.zelnix.ai.domain.voice.VoiceState
import com.zelnix.ai.domain.voice.WakeRunnerStatus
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
import com.zelnix.ai.testing.MainDispatcherRule
import com.zelnix.ai.testing.okResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VoiceViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val stt = FakeSpeechToText()
    private val tts = FakeTts()
    private val permissions = FakePermissionChecker()
    private val openAi = FakeAiClient(AiProviderId.OPENAI, okResponse("Hello there!", AiProviderId.OPENAI, "gpt-x"))
    private val repo = FakeChatRepository()
    private val wake = MutableStateFlow(WakeRunnerStatus())

    private val engine = ChatEngine(
        repo,
        AiRouter(
            listOf(openAi, FakeAiClient(AiProviderId.GEMINI, okResponse("x", AiProviderId.GEMINI))),
            FakeSecretStore(mapOf(AiProviderId.OPENAI.secretKey to "sk-test")),
            FakeSettingsRepository(),
            Dispatchers.Unconfined
        )
    )

    private fun vm(voice: VoiceSettings = VoiceSettings(), chatId: Long? = null): VoiceViewModel {
        val voiceRepo = FakeVoiceSettingsRepository(voice)
        val output = SpeechOutput(
            voiceRepo, FakeSecretStore(), FakeCloudSpeech(), FakeAudioPlayer(), tts,
            FakeAudioFocus(), Dispatchers.Unconfined
        )
        val conversation = VoiceConversation(
            stt, output, engine, voiceRepo, permissions, postSpeechPauseMs = 0
        )
        return VoiceViewModel(chatId, conversation, output, repo, wake, permissions, stt)
    }

    private fun heard(text: String) = VoiceResult.Success(text)

    @Test
    fun talkingCompletesATurnAndShowsTheTranscript() {
        stt.script.add(heard("What is Kotlin"))
        val vm = vm()

        vm.startTurn()

        val state = vm.uiState.value
        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), state.messages.map { it.role })
        assertEquals(VoiceMode.NONE, state.mode)
        assertEquals(VoiceState.IDLE, state.voiceState)
        assertNull(state.notice)
        assertNotNull(state.chatId)
        assertEquals("What is Kotlin", state.lastHeard)
    }

    @Test
    fun aDeniedMicrophoneBlocksAndExplains() {
        permissions.granted = emptySet()
        val vm = vm()

        vm.startTurn()

        val state = vm.uiState.value
        assertEquals(0, stt.listens)
        assertFalse(state.micGranted)
        assertEquals(VoiceError.PermissionDenied.userMessage, state.notice?.text)
    }

    @Test
    fun noRecognizerBlocksAndExplains() {
        stt.available = false
        val vm = vm()

        vm.startTurn()

        assertEquals(0, stt.listens)
        assertFalse(vm.uiState.value.recognizerAvailable)
        assertEquals(VoiceError.RecognizerUnavailable.userMessage, vm.uiState.value.notice?.text)
    }

    @Test
    fun wakeWordListeningBlocksTalkingInTheApp() {
        wake.value = WakeRunnerStatus(WakeRunnerStatus.Phase.WAITING)
        val vm = vm()

        vm.startTurn()

        assertTrue(vm.uiState.value.wakeActive)
        assertEquals(0, stt.listens)
        assertEquals(MessageKind.WARNING, vm.uiState.value.notice?.kind)
    }

    @Test
    fun anAiFailureOffersToRetryInTheChat() {
        openAi.result = AiResult.Failure(AiError.ServerError(AiProviderId.OPENAI, 503))
        stt.script.add(heard("Hi"))
        val vm = vm()

        vm.startTurn()

        val state = vm.uiState.value
        assertEquals(MessageKind.ERROR, state.notice?.kind)
        assertNotNull(state.retryChatId)
        assertEquals(state.chatId, state.retryChatId)
        assertEquals(listOf(ChatRole.USER), state.messages.map { it.role })
    }

    @Test
    fun stopIfActiveCancelsARunningTurn() {
        stt.onListen = { kotlinx.coroutines.awaitCancellation() }
        val vm = vm()

        vm.startTurn()
        assertEquals(VoiceMode.SINGLE, vm.uiState.value.mode)

        vm.stopIfActive()

        assertEquals(VoiceMode.NONE, vm.uiState.value.mode)
        assertEquals(VoiceState.IDLE, vm.uiState.value.voiceState)
    }

    @Test
    fun stopIfActiveDoesNothingWhenIdle() {
        val vm = vm()

        vm.stopIfActive()

        assertEquals(VoiceMode.NONE, vm.uiState.value.mode)
        assertNull(vm.uiState.value.notice)
    }

    @Test
    fun stoppingCancelsAListeningTurn() {
        stt.onListen = { awaitCancellation() }
        val vm = vm()

        vm.startTurn()
        assertEquals(VoiceMode.SINGLE, vm.uiState.value.mode)
        assertEquals(VoiceState.LISTENING, vm.uiState.value.voiceState)

        vm.stop()

        assertEquals(VoiceMode.NONE, vm.uiState.value.mode)
        assertEquals(VoiceState.IDLE, vm.uiState.value.voiceState)
    }

    @Test
    fun aPhoneVoiceFallbackIsReportedToTheUser() {
        stt.script.add(heard("Hi"))
        val vm = vm(VoiceSettings(provider = VoiceProviderId.ELEVENLABS))

        vm.startTurn()

        val notice = vm.uiState.value.notice!!
        assertEquals(MessageKind.WARNING, notice.kind)
        assertTrue(notice.text.contains("ElevenLabs"))
        assertEquals("Hello there!", tts.spoken.single().text)
    }

    @Test
    fun keepTalkingEndsAfterSilenceAndSaysSo() {
        stt.script.add(heard("one"))
        val vm = vm()

        vm.startContinuous()

        val state = vm.uiState.value
        assertEquals(VoiceMode.NONE, state.mode)
        assertEquals(2, state.messages.size)
        assertTrue(state.notice!!.text.contains("ended after a pause"))
    }

    @Test
    fun aNewConversationClearsTheTranscript() {
        stt.script.add(heard("Hi"))
        val vm = vm()
        vm.startTurn()
        assertEquals(2, vm.uiState.value.messages.size)

        vm.newChat()

        assertNull(vm.uiState.value.chatId)
        assertTrue(vm.uiState.value.messages.isEmpty())
    }

    @Test
    fun openingWithAChatContinuesIt() {
        val id = (runBlocking { repo.createChat("Earlier") } as com.zelnix.ai.domain.model.DataResult.Ok).value
        val vm = vm(chatId = id)
        assertEquals(id, vm.uiState.value.chatId)
    }
}
