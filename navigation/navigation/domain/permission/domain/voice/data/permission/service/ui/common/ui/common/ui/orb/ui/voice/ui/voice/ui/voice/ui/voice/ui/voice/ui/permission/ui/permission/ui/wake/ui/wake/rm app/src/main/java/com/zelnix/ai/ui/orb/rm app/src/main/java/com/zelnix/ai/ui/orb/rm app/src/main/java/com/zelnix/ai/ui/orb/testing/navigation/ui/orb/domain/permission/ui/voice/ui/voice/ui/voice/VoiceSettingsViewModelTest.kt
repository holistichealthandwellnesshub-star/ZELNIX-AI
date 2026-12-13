package com.zelnix.ai.ui.voice

import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.domain.voice.PreviewText
import com.zelnix.ai.domain.voice.SpeechOutput
import com.zelnix.ai.domain.voice.VoiceError
import com.zelnix.ai.domain.voice.VoiceLanguage
import com.zelnix.ai.domain.voice.VoiceProviderId
import com.zelnix.ai.domain.voice.VoiceResult
import com.zelnix.ai.domain.voice.VoiceSecrets
import com.zelnix.ai.domain.voice.VoiceSettings
import com.zelnix.ai.testing.FakeAudioFocus
import com.zelnix.ai.testing.FakeAudioPlayer
import com.zelnix.ai.testing.FakeCloudSpeech
import com.zelnix.ai.testing.FakeSecretStore
import com.zelnix.ai.testing.FakeSpeechToText
import com.zelnix.ai.testing.FakeTts
import com.zelnix.ai.testing.FakeVoiceSettingsRepository
import com.zelnix.ai.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VoiceSettingsViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val voiceRepo = FakeVoiceSettingsRepository()
    private val secrets = FakeSecretStore()
    private val tts = FakeTts()
    private val stt = FakeSpeechToText()
    private var busy = false

    private val output = SpeechOutput(
        voiceRepo, secrets, FakeCloudSpeech(), FakeAudioPlayer(), tts,
        FakeAudioFocus(), Dispatchers.Unconfined
    )

    private fun vm() = VoiceSettingsViewModel(
        voiceRepo, secrets, output, { busy }, stt, tts, Dispatchers.Unconfined
    )

    @Test
    fun availabilityIsReported() {
        stt.available = false
        val state = vm().uiState.value
        assertEquals(false, state.recognizerAvailable)
        assertEquals(true, state.ttsAvailable)
    }

    @Test
    fun savingAKeyStoresItTrimmedAndNeverEchoesIt() {
        val vm = vm()
        vm.setKeyInput("  el-key-123  ")
        vm.saveKey()

        val state = vm.uiState.value
        assertEquals("el-key-123", secrets.map[VoiceSecrets.ELEVENLABS_KEY])
        assertTrue(state.hasCloudKey)
        assertEquals("", state.keyInput)
        assertEquals(MessageKind.SUCCESS, state.message?.kind)
        assertFalse(state.message!!.text.contains("el-key-123"))
    }

    @Test
    fun blankAndMalformedKeysAreRejected() {
        val vm = vm()
        vm.saveKey()
        assertEquals(MessageKind.WARNING, vm.uiState.value.message?.kind)

        vm.setKeyInput("has space")
        vm.saveKey()
        assertEquals(MessageKind.ERROR, vm.uiState.value.message?.kind)
        assertTrue(secrets.map.isEmpty())
    }

    @Test
    fun deletingTheKey() {
        secrets.map[VoiceSecrets.ELEVENLABS_KEY] = "el-key"
        val vm = vm()
        assertTrue(vm.uiState.value.hasCloudKey)

        vm.deleteKey()

        assertFalse(vm.uiState.value.hasCloudKey)
        assertTrue(secrets.map.isEmpty())
    }

    @Test
    fun aVoiceIdIsSavedAndAnUnsafeOneIsRejected() {
        val vm = vm()
        vm.setVoiceIdInput("../admin")
        vm.saveVoiceId()
        assertEquals(MessageKind.ERROR, vm.uiState.value.message?.kind)
        assertEquals("", vm.uiState.value.settings.cloudVoiceId)

        vm.setVoiceIdInput("  abc123 ")
        assertTrue(vm.uiState.value.voiceIdDirty)
        vm.saveVoiceId()

        assertEquals("abc123", vm.uiState.value.settings.cloudVoiceId)
        assertNull(vm.uiState.value.voiceIdInput)
        assertFalse(vm.uiState.value.voiceIdDirty)
    }

    @Test
    fun theModelCanBeSavedAndReset() {
        val vm = vm()
        vm.setModelInput("my-model")
        vm.saveModel()
        assertEquals("my-model", vm.uiState.value.settings.cloudModel)

        vm.resetModel()
        assertEquals("", voiceRepo.settingsSnapshotModel())
    }

    @Test
    fun theSpeedIsSavedWhenTheSliderIsReleased() {
        val vm = vm()
        vm.onRateChange(1.7f)
        assertEquals(1.7f, vm.uiState.value.rateValue, 0f)

        vm.commitRate()

        assertEquals(1.7f, vm.uiState.value.settings.speechRate, 0f)
        assertNull(vm.uiState.value.rateInput)
    }

    @Test
    fun previewSpeaksTheSampleWithThePhoneVoice() {
        val vm = vm()
        vm.preview()

        assertEquals(PreviewText.ENGLISH, tts.spoken.single().text)
        assertEquals(MessageKind.SUCCESS, vm.uiState.value.message?.kind)
        assertFalse(vm.uiState.value.previewing)
    }

    @Test
    fun previewUsesHindiForHindi() {
        runBlocking { voiceRepo.setLanguage(VoiceLanguage.HINDI) }
        val vm = vm()
        vm.preview()
        assertEquals(PreviewText.HINDI, tts.spoken.single().text)
        assertEquals("hi-IN", tts.spoken.single().languageTag)
    }

    @Test
    fun previewReportsAnElevenLabsFallback() {
        runBlocking { voiceRepo.setProvider(VoiceProviderId.ELEVENLABS) }
        val vm = vm()
        vm.preview()

        val message = vm.uiState.value.message!!
        assertEquals(MessageKind.WARNING, message.kind)
        assertTrue(message.text.contains("ElevenLabs"))
        assertEquals(1, tts.spoken.size)
    }

    @Test
    fun previewIsBlockedWhileAConversationRuns() {
        busy = true
        val vm = vm()
        vm.preview()

        assertEquals(MessageKind.WARNING, vm.uiState.value.message?.kind)
        assertTrue(tts.spoken.isEmpty())
    }

    @Test
    fun aPreviewFailureIsShown() {
        tts.result = VoiceResult.Failure(VoiceError.TtsFailed)
        val vm = vm()
        vm.preview()

        assertEquals(MessageKind.ERROR, vm.uiState.value.message?.kind)
        assertEquals(VoiceError.TtsFailed.userMessage, vm.uiState.value.message?.text)
    }

    private fun FakeVoiceSettingsRepository.settingsSnapshotModel(): String =
        runBlocking { settings.let { flow -> kotlinx.coroutines.flow.first(flow) } }.cloudModel
            .let { if (it == VoiceSettings.DEFAULT_CLOUD_MODEL) "" else it }
}
