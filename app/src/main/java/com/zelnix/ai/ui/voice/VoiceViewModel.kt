package com.zelnix.ai.ui.voice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.core.UiMessage
import com.zelnix.ai.domain.model.chat.ChatMessage
import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.domain.permission.PermissionChecker
import com.zelnix.ai.domain.repository.ChatRepository
import com.zelnix.ai.domain.voice.SpeechOutput
import com.zelnix.ai.domain.voice.SpeechToText
import com.zelnix.ai.domain.voice.TurnOutcome
import com.zelnix.ai.domain.voice.VoiceConversation
import com.zelnix.ai.domain.voice.VoiceError
import com.zelnix.ai.domain.voice.VoiceState
import com.zelnix.ai.domain.voice.WakeRunnerStatus
import com.zelnix.ai.zelnixApplication
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class VoiceMode { NONE, SINGLE, CONTINUOUS }

data class VoiceUiState(
    val voiceState: VoiceState = VoiceState.IDLE,
    val error: VoiceError? = null,
    val partialText: String = "",
    val lastHeard: String? = null,
    val chatId: Long? = null,
    val messages: List<ChatMessage> = emptyList(),
    val mode: VoiceMode = VoiceMode.NONE,
    val micGranted: Boolean = true,
    val recognizerAvailable: Boolean = true,
    val wakeActive: Boolean = false,
    val notice: UiMessage? = null,
    val retryChatId: Long? = null
) {
    val active: Boolean get() = mode != VoiceMode.NONE
}

/**
 * Drives one voice screen. The conversation object is shared with the wake-word runner, so only
 * one of them can use the microphone at a time. Leaving the screen cancels a running turn.
 */
class VoiceViewModel(
    initialChatId: Long?,
    private val conversation: VoiceConversation,
    private val output: SpeechOutput,
    chats: ChatRepository,
    private val wakeStatus: StateFlow<WakeRunnerStatus>,
    private val permissions: PermissionChecker,
    private val stt: SpeechToText
) : ViewModel() {

    private data class Local(
        val mode: VoiceMode = VoiceMode.NONE,
        val micGranted: Boolean,
        val recognizerAvailable: Boolean,
        val notice: UiMessage? = null,
        val retryChatId: Long? = null
    )

    private data class Snapshot(
        val state: VoiceState,
        val error: VoiceError?,
        val partial: String,
        val heard: String?,
        val chatId: Long?
    )

    private val local = MutableStateFlow(
        Local(
            micGranted = permissions.isGranted(AppPermission.MICROPHONE),
            recognizerAvailable = stt.isAvailable()
        )
    )
    private var job: Job? = null

    init {
        // Returns false while another owner (for example wake-word listening) is mid-turn.
        conversation.useChat(initialChatId)
    }

    private val snapshot: Flow<Snapshot> = combine(
        conversation.state,
        conversation.error,
        conversation.partialText,
        conversation.lastHeard,
        conversation.chatId
    ) { state, error, partial, heard, chatId -> Snapshot(state, error, partial, heard, chatId) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val messages: Flow<List<ChatMessage>> = conversation.chatId.flatMapLatest { id ->
        if (id == null) {
            flowOf(emptyList())
        } else {
            chats.observeMessages(id).catch { emit(emptyList()) }
        }
    }

    val uiState: StateFlow<VoiceUiState> =
        combine(snapshot, messages, wakeStatus, local) { s, m, wake, l ->
            VoiceUiState(
                voiceState = s.state,
                error = s.error,
                partialText = s.partial,
                lastHeard = s.heard,
                chatId = s.chatId,
                messages = m,
                mode = l.mode,
                micGranted = l.micGranted,
                recognizerAvailable = l.recognizerAvailable,
                wakeActive = wake.phase != WakeRunnerStatus.Phase.STOPPED,
                notice = l.notice,
                retryChatId = l.retryChatId
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, VoiceUiState(chatId = initialChatId))

    fun startTurn() = start(VoiceMode.SINGLE)

    fun startContinuous() = start(VoiceMode.CONTINUOUS)

    /** Stops listening, thinking or speaking right away. */
    fun stop() {
        job?.cancel()
        output.stop()
    }

    /** Called when the screen is covered or the app goes to the background: voice must not keep the microphone. */
    fun stopIfActive() {
        if (job?.isActive == true) stop()
    }

    /** Cuts the assistant off while it speaks. In continuous mode it then listens again. */
    fun interrupt() = conversation.interrupt()

    /** Starts a new conversation. Ignored while a turn is running. */
    fun newChat() {
        if (job?.isActive == true || conversation.isBusy) return
        if (conversation.useChat(null)) {
            local.update { it.copy(notice = null, retryChatId = null) }
        }
    }

    fun refreshPermissions() {
        local.update {
            it.copy(
                micGranted = permissions.isGranted(AppPermission.MICROPHONE),
                recognizerAvailable = stt.isAvailable()
            )
        }
    }

    fun dismissNotice() = local.update { it.copy(notice = null) }

    private fun start(mode: VoiceMode) {
        if (job?.isActive == true || conversation.isBusy) return
        refreshPermissions()
        val current = local.value
        val blocked: UiMessage? = when {
            wakeStatus.value.phase != WakeRunnerStatus.Phase.STOPPED -> UiMessage(
                "Wake word listening is using the microphone. Stop it first.",
                MessageKind.WARNING
            )
            !current.recognizerAvailable -> UiMessage(
                VoiceError.RecognizerUnavailable.userMessage,
                MessageKind.ERROR
            )
            !current.micGranted -> UiMessage(
                VoiceError.PermissionDenied.userMessage,
                MessageKind.WARNING
            )
            else -> null
        }
        if (blocked != null) {
            local.update { it.copy(notice = blocked) }
            return
        }

        local.update { it.copy(mode = mode, notice = null, retryChatId = null) }
        job = viewModelScope.launch {
            try {
                val outcome = if (mode == VoiceMode.SINGLE) {
                    conversation.turn()
                } else {
                    conversation.runContinuous()
                }
                report(outcome, mode)
            } finally {
                local.update { it.copy(mode = VoiceMode.NONE) }
            }
        }
    }

    private fun report(outcome: TurnOutcome, mode: VoiceMode) {
        val retry = if (outcome is TurnOutcome.AiFailed) conversation.chatId.value else null
        local.update {
            it.copy(notice = VoiceNotices.forOutcome(outcome, mode), retryChatId = retry)
        }
    }

    companion object {
        fun factory(chatId: Long?): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val c = zelnixApplication().container
                VoiceViewModel(
                    initialChatId = chatId,
                    conversation = c.voiceConversation,
                    output = c.speechOutput,
                    chats = c.chatRepository,
                    wakeStatus = c.wakeWordRunner.status,
                    permissions = c.permissionChecker,
                    stt = c.speechToText
                )
            }
        }
    }
}
