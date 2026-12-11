package com.zelnix.ai.ui.orb

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zelnix.ai.domain.chat.ChatEngine
import com.zelnix.ai.domain.chat.ChatOutcome
import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.domain.permission.PermissionChecker
import com.zelnix.ai.domain.voice.SpeechToText
import com.zelnix.ai.domain.voice.TextToSpeechPort
import com.zelnix.ai.domain.voice.VoiceError
import com.zelnix.ai.domain.voice.VoiceResult
import com.zelnix.ai.domain.voice.VoiceSettings
import com.zelnix.ai.domain.voice.VoiceSettingsRepository
import com.zelnix.ai.domain.voice.VoiceSettingsResult
import com.zelnix.ai.domain.voice.VoiceState
import com.zelnix.ai.zelnixApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AssistantVoiceUiState(
    val voiceState: VoiceState = VoiceState.IDLE,
    val partialTranscript: String = "",
    val transcript: String = "",
    val reply: String = "",
    val errorMessage: String? = null,
    val chatId: Long? = null,
    val voiceSettings: VoiceSettings = VoiceSettings(),
    val settingsMessage: String? = null
) {
    val isListening: Boolean get() = voiceState == VoiceState.LISTENING
    val isSpeaking: Boolean get() = voiceState == VoiceState.SPEAKING
    val isWorking: Boolean
        get() = voiceState == VoiceState.LISTENING ||
            voiceState == VoiceState.THINKING ||
            voiceState == VoiceState.SPEAKING
}

/**
 * Connects the Android speech adapters to the existing ChatEngine.
 *
 * This is foreground, one-turn voice interaction only. It does not keep the
 * microphone open in the background or implement an always-on wake word.
 */
class AssistantVoiceViewModel(
    private val chatEngine: ChatEngine,
    private val speechToText: SpeechToText,
    private val textToSpeech: TextToSpeechPort,
    private val permissionChecker: PermissionChecker,
    private val voiceSettingsRepository: VoiceSettingsRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(AssistantVoiceUiState())
    val uiState: StateFlow<AssistantVoiceUiState> = mutableState.asStateFlow()

    private var listenJob: Job? = null

    init {
        viewModelScope.launch {
            voiceSettingsRepository.settings.collect { settings ->
                mutableState.update { it.copy(voiceSettings = settings) }
            }
        }
    }

    fun saveVoiceSettings(settings: VoiceSettings) {
        viewModelScope.launch {
            when (val result = voiceSettingsRepository.save(settings)) {
                VoiceSettingsResult.Saved -> mutableState.update {
                    it.copy(settingsMessage = "Voice settings saved.")
                }
                is VoiceSettingsResult.Failed -> mutableState.update {
                    it.copy(settingsMessage = result.message)
                }
            }
        }
    }

    fun onMicrophonePermissionResult(granted: Boolean) {
        if (granted) {
            startListening()
        } else {
            mutableState.update {
                it.copy(
                    voiceState = VoiceState.ERROR,
                    errorMessage = VoiceError.PermissionDenied.userMessage
                )
            }
        }
    }

    fun startListening() {
        if (mutableState.value.isWorking) return
        if (!permissionChecker.isGranted(AppPermission.MICROPHONE)) {
            mutableState.update {
                it.copy(
                    voiceState = VoiceState.ERROR,
                    errorMessage = VoiceError.PermissionDenied.userMessage
                )
            }
            return
        }
        if (!speechToText.isAvailable()) {
            mutableState.update {
                it.copy(
                    voiceState = VoiceState.ERROR,
                    errorMessage = VoiceError.RecognizerUnavailable.userMessage
                )
            }
            return
        }

        listenJob = viewModelScope.launch {
            mutableState.update {
                it.copy(
                    voiceState = VoiceState.LISTENING,
                    partialTranscript = "",
                    errorMessage = null
                )
            }
            try {
                when (val heard = speechToText.listenOnce(languageTag = mutableState.value.voiceSettings.languageTag) { partial ->
                    mutableState.update {
                        it.copy(partialTranscript = partial)
                    }
                }) {
                    is VoiceResult.Failure -> showError(heard.error)
                    is VoiceResult.Success -> {
                        val text = heard.value.trim()
                        if (text.isEmpty()) {
                            showError(VoiceError.NoSpeech)
                        } else {
                            mutableState.update {
                                it.copy(
                                    voiceState = VoiceState.THINKING,
                                    transcript = text,
                                    partialTranscript = "",
                                    errorMessage = null
                                )
                            }
                            requestReply(text)
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                showError(VoiceError.Unknown(null))
            }
        }
    }

    /** Stops the active listening or speaking operation. */
    fun stopVoice() {
        val current = mutableState.value.voiceState
        if (current == VoiceState.LISTENING ||
            current == VoiceState.THINKING ||
            current == VoiceState.SPEAKING
        ) {
            listenJob?.cancel()
            listenJob = null
        }
        if (current == VoiceState.SPEAKING) {
            textToSpeech.stop()
        }
        mutableState.update {
            it.copy(
                voiceState = VoiceState.INTERRUPTED,
                partialTranscript = "",
                errorMessage = null
            )
        }
    }

    fun resetToIdle() {
        if (!mutableState.value.isWorking) {
            mutableState.update {
                it.copy(voiceState = VoiceState.IDLE, errorMessage = null)
            }
        }
    }

    private suspend fun requestReply(text: String) {
        when (val outcome = chatEngine.send(mutableState.value.chatId, text)) {
            is ChatOutcome.Replied -> {
                mutableState.update {
                    it.copy(
                        chatId = outcome.chatId,
                        reply = outcome.routed.response.text,
                        voiceState = VoiceState.SPEAKING,
                        errorMessage = null
                    )
                }
                speakReply(outcome.routed.response.text)
            }
            is ChatOutcome.ReplyNotSaved -> {
                mutableState.update {
                    it.copy(
                        chatId = outcome.chatId,
                        reply = outcome.routed.response.text,
                        voiceState = VoiceState.SPEAKING,
                        errorMessage = "Reply received but could not be saved: ${outcome.message}"
                    )
                }
                speakReply(outcome.routed.response.text)
            }
            is ChatOutcome.AiFailed -> showErrorMessage(outcome.error.userMessage)
            is ChatOutcome.StorageFailed -> showErrorMessage(outcome.message)
            is ChatOutcome.Rejected -> showErrorMessage(outcome.message)
        }
    }

    private suspend fun speakReply(text: String) {
        when (val spoken = textToSpeech.speak(
            text,
            languageTag = mutableState.value.voiceSettings.languageTag,
            rate = mutableState.value.voiceSettings.speechRate
        )) {
            is VoiceResult.Success -> mutableState.update {
                it.copy(voiceState = VoiceState.IDLE)
            }
            is VoiceResult.Failure -> showError(spoken.error)
        }
    }

    private fun showError(error: VoiceError) = showErrorMessage(error.userMessage)

    private fun showErrorMessage(message: String) {
        mutableState.update {
            it.copy(voiceState = VoiceState.ERROR, errorMessage = message)
        }
    }

    override fun onCleared() {
        listenJob?.cancel()
        textToSpeech.stop()
        textToSpeech.shutdown()
        super.onCleared()
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = zelnixApplication().container
                AssistantVoiceViewModel(
                    chatEngine = container.chatEngine,
                    speechToText = container.speechToText,
                    textToSpeech = container.textToSpeech,
                    permissionChecker = container.permissionChecker,
                    voiceSettingsRepository = container.voiceSettingsRepository
                )
            }
        }
    }
}
