package com.zelnix.ai.ui.voice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.core.UiMessage
import com.zelnix.ai.data.remote.ApiKeyFormat
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.repository.SecretStore
import com.zelnix.ai.domain.repository.VoiceSettingsRepository
import com.zelnix.ai.domain.voice.PreviewText
import com.zelnix.ai.domain.voice.SpeechOutput
import com.zelnix.ai.domain.voice.SpeechToText
import com.zelnix.ai.domain.voice.TextToSpeechPort
import com.zelnix.ai.domain.voice.VoiceIds
import com.zelnix.ai.domain.voice.VoiceLanguage
import com.zelnix.ai.domain.voice.VoiceProviderId
import com.zelnix.ai.domain.voice.VoiceSecrets
import com.zelnix.ai.domain.voice.VoiceSettings
import com.zelnix.ai.zelnixApplication
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Text fields hold null until the user edits them, so they then show the saved value.
 * [rateInput] is the slider position while it is being dragged.
 */
data class VoiceSettingsUiState(
    val settings: VoiceSettings = VoiceSettings(),
    val hasCloudKey: Boolean = false,
    val keyInput: String = "",
    val voiceIdInput: String? = null,
    val modelInput: String? = null,
    val rateInput: Float? = null,
    val recognizerAvailable: Boolean? = null,
    val ttsAvailable: Boolean? = null,
    val working: Boolean = false,
    val previewing: Boolean = false,
    val message: UiMessage? = null
) {
    val voiceIdText: String get() = voiceIdInput ?: settings.cloudVoiceId
    val modelText: String get() = modelInput ?: settings.cloudModel
    val rateValue: Float get() = rateInput ?: settings.speechRate
    val voiceIdDirty: Boolean get() = voiceIdInput != null && voiceIdInput.trim() != settings.cloudVoiceId
    val modelDirty: Boolean get() = modelInput != null && modelInput.trim() != settings.cloudModel
    val hasUnsavedEdits: Boolean get() = voiceIdDirty || modelDirty
    val cloudReady: Boolean get() = hasCloudKey && settings.cloudVoiceId.isNotBlank()
}

class VoiceSettingsViewModel(
    private val repository: VoiceSettingsRepository,
    private val secrets: SecretStore,
    private val output: SpeechOutput,
    private val conversationBusy: () -> Boolean,
    private val stt: SpeechToText,
    private val tts: TextToSpeechPort,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _state = MutableStateFlow(VoiceSettingsUiState())
    val uiState: StateFlow<VoiceSettingsUiState> = _state.asStateFlow()

    private var previewJob: Job? = null

    init {
        viewModelScope.launch {
            repository.settings.collect { s -> _state.update { it.copy(settings = s) } }
        }
        viewModelScope.launch {
            val has = withContext(io) { secrets.has(VoiceSecrets.ELEVENLABS_KEY) }
            _state.update { it.copy(hasCloudKey = has) }
        }
        viewModelScope.launch {
            val recognizer = stt.isAvailable()
            val speaker = tts.isAvailable()
            _state.update { it.copy(recognizerAvailable = recognizer, ttsAvailable = speaker) }
        }
    }

    fun setLanguage(language: VoiceLanguage) {
        viewModelScope.launch { report(repository.setLanguage(language)) }
    }

    fun setProvider(provider: VoiceProviderId) {
        viewModelScope.launch { report(repository.setProvider(provider)) }
    }

    fun onRateChange(rate: Float) = _state.update { it.copy(rateInput = rate) }

    /** Saves the slider position when the user lets go. */
    fun commitRate() {
        val rate = _state.value.rateInput ?: return
        viewModelScope.launch {
            when (val result = repository.setSpeechRate(rate)) {
                is DataResult.Ok -> _state.update { it.copy(rateInput = null, message = null) }
                is DataResult.Failed -> {
                    _state.update { it.copy(rateInput = null) }
                    say(result.message, MessageKind.ERROR)
                }
            }
        }
    }

    fun setKeyInput(text: String) = _state.update { it.copy(keyInput = text) }

    fun saveKey() {
        val current = _state.value
        if (current.working) return
        val key = current.keyInput.trim()
        if (key.isEmpty()) {
            say("Paste an API key first.", MessageKind.WARNING)
            return
        }
        if (!ApiKeyFormat.isPlausible(key)) {
            say(
                "The key contains characters that are not allowed, such as spaces, line breaks " +
                    "or non-English letters. Check what you pasted.",
                MessageKind.ERROR
            )
            return
        }
        _state.update { it.copy(working = true, message = null) }
        viewModelScope.launch {
            val stored = withContext(io) { secrets.put(VoiceSecrets.ELEVENLABS_KEY, key) }
            _state.update {
                if (stored) {
                    it.copy(
                        working = false,
                        hasCloudKey = true,
                        keyInput = "",
                        message = UiMessage(
                            "Key saved on this device. It has not been tested yet. Use Preview.",
                            MessageKind.SUCCESS
                        )
                    )
                } else {
                    it.copy(
                        working = false,
                        message = UiMessage(
                            "Could not store the key securely on this device.",
                            MessageKind.ERROR
                        )
                    )
                }
            }
        }
    }

    fun deleteKey() {
        if (_state.value.working) return
        _state.update { it.copy(working = true, message = null) }
        viewModelScope.launch {
            withContext(io) { secrets.delete(VoiceSecrets.ELEVENLABS_KEY) }
            _state.update {
                it.copy(
                    working = false,
                    hasCloudKey = false,
                    keyInput = "",
                    message = UiMessage("ElevenLabs key deleted from this device.", MessageKind.INFO)
                )
            }
        }
    }

    fun setVoiceIdInput(text: String) = _state.update { it.copy(voiceIdInput = text) }

    fun saveVoiceId() {
        val text = _state.value.voiceIdInput?.trim() ?: return
        if (text.isNotEmpty() && !VoiceIds.isValid(text)) {
            say(
                "A voice ID may contain only letters, digits, - and _ " +
                    "(up to ${VoiceIds.MAX_LENGTH} characters).",
                MessageKind.ERROR
            )
            return
        }
        viewModelScope.launch {
            when (val result = repository.setCloudVoiceId(text)) {
                is DataResult.Ok -> _state.update {
                    it.copy(
                        voiceIdInput = null,
                        message = UiMessage("Voice ID saved. Use Preview to test it.", MessageKind.SUCCESS)
                    )
                }
                is DataResult.Failed -> say(result.message, MessageKind.ERROR)
            }
        }
    }

    fun setModelInput(text: String) = _state.update { it.copy(modelInput = text) }

    fun saveModel() {
        val text = _state.value.modelInput ?: return
        viewModelScope.launch {
            when (val result = repository.setCloudModel(text)) {
                is DataResult.Ok -> _state.update {
                    it.copy(
                        modelInput = null,
                        message = UiMessage("Model saved. Use Preview to test it.", MessageKind.SUCCESS)
                    )
                }
                is DataResult.Failed -> say(result.message, MessageKind.ERROR)
            }
        }
    }

    fun resetModel() {
        viewModelScope.launch {
            when (val result = repository.setCloudModel("")) {
                is DataResult.Ok -> _state.update {
                    it.copy(
                        modelInput = null,
                        message = UiMessage("Model reset to the suggested one.", MessageKind.INFO)
                    )
                }
                is DataResult.Failed -> say(result.message, MessageKind.ERROR)
            }
        }
    }

    /**
     * Speaks a sample sentence with the saved settings. With ElevenLabs it uses a few characters of
     * your quota and sends the sentence to ElevenLabs.
     */
    fun preview() {
        if (previewJob?.isActive == true) return
        if (conversationBusy()) {
            say("Voice is in use by a conversation. Try again when it finishes.", MessageKind.WARNING)
            return
        }
        _state.update { it.copy(previewing = true, message = null) }
        previewJob = viewModelScope.launch {
            try {
                val language = repository.settings.first().language
                val result = output.speak(PreviewText.forLanguage(language))
                _state.update { it.copy(message = VoiceNotices.forPreview(result)) }
            } finally {
                _state.update { it.copy(previewing = false) }
            }
        }
    }

    fun stopPreview() {
        previewJob?.cancel()
        output.stop()
    }

    private fun report(result: DataResult<Unit>) {
        if (result is DataResult.Failed) say(result.message, MessageKind.ERROR)
    }

    private fun say(text: String, kind: MessageKind) =
        _state.update { it.copy(message = UiMessage(text, kind)) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val c = zelnixApplication().container
                VoiceSettingsViewModel(
                    repository = c.voiceSettingsRepository,
                    secrets = c.secretStore,
                    output = c.speechOutput,
                    conversationBusy = { c.voiceConversation.isBusy },
                    stt = c.speechToText,
                    tts = c.textToSpeech
                )
            }
        }
    }
}
