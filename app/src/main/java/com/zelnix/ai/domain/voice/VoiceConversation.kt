package com.zelnix.ai.domain.voice

import com.zelnix.ai.domain.chat.ChatEngine
import com.zelnix.ai.domain.chat.ChatOutcome
import com.zelnix.ai.domain.model.ai.AiError
import com.zelnix.ai.domain.model.ai.RoutedResponse
import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.domain.permission.PermissionChecker
import com.zelnix.ai.domain.repository.VoiceSettingsRepository
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

/** How one voice turn ended. Failures never create assistant messages in the chat. */
sealed interface TurnOutcome {
    /** The reply was spoken. [saved] is false if it could not be stored in the chat. */
    data class Completed(
        val heard: String,
        val routed: RoutedResponse,
        val spoken: SpokenResult,
        val saved: Boolean
    ) : TurnOutcome

    /** A real reply exists (and is in the chat) but could not be spoken. */
    data class SpeechFailed(
        val heard: String,
        val routed: RoutedResponse,
        val error: VoiceError
    ) : TurnOutcome

    /** Nothing usable was heard, or listening failed. Silence and "no match" are [VoiceError.NoSpeech] and [VoiceError.NoMatch]. */
    data class ListenFailed(val error: VoiceError) : TurnOutcome

    /** The message is saved in the chat but the AI provider failed. */
    data class AiFailed(val heard: String, val error: AiError) : TurnOutcome

    data class StorageFailed(val message: String) : TurnOutcome

    /** The user cut the assistant off while it was speaking. */
    data class Interrupted(val heard: String) : TurnOutcome

    /** The turn ended without the user asking, for example when another app took the audio. */
    data object Stopped : TurnOutcome

    /** Another turn is already running. */
    data object Busy : TurnOutcome
}

internal fun VoiceError.isSilence(): Boolean =
    this == VoiceError.NoSpeech || this == VoiceError.NoMatch

/**
 * One voice conversation: listen, ask the AI, speak the answer. The same chat is used for every
 * turn. Cancelling the coroutine that runs [turn] or [runContinuous] stops the microphone and
 * speech. Only one turn can run at a time.
 */
class VoiceConversation(
    private val stt: SpeechToText,
    private val output: SpeechOutput,
    private val engine: ChatEngine,
    private val settings: VoiceSettingsRepository,
    private val permissions: PermissionChecker,
    val machine: VoiceStateMachine = VoiceStateMachine(),
    private val postSpeechPauseMs: Long = DEFAULT_POST_SPEECH_PAUSE_MS
) {
    private val running = AtomicBoolean(false)
    @Volatile private var interruptRequested = false

    private val _chatId = MutableStateFlow<Long?>(null)
    val chatId: StateFlow<Long?> = _chatId.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _lastHeard = MutableStateFlow<String?>(null)
    val lastHeard: StateFlow<String?> = _lastHeard.asStateFlow()

    val state: StateFlow<VoiceState> get() = machine.state
    val error: StateFlow<VoiceError?> get() = machine.error
    val isBusy: Boolean get() = running.get()

    /** Continues an existing chat (or starts a new one with null). Returns false while a turn runs. */
    fun useChat(chatId: Long?): Boolean {
        if (running.get()) return false
        _chatId.value = chatId
        return true
    }

    /** Barge-in: stops speech so the assistant can listen. Does nothing unless it is speaking. */
    fun interrupt() {
        if (machine.state.value == VoiceState.SPEAKING) {
            interruptRequested = true
            output.stop()
        }
    }

    /**
     * Runs one turn. With [initialText] the listening step is skipped (used after a wake phrase
     * that already contained a command). Cancellation stops everything and is rethrown.
     */
    suspend fun turn(initialText: String? = null): TurnOutcome {
        if (!running.compareAndSet(false, true)) return TurnOutcome.Busy
        interruptRequested = false
        _partialText.value = ""
        try {
            return runTurn(initialText)
        } catch (e: CancellationException) {
            output.stop()
            machine.dispatch(VoiceEvent.Reset)
            throw e
        } finally {
            _partialText.value = ""
            running.set(false)
        }
    }

    /**
     * Repeats turns until something ends the conversation: a failure, [maxIdleTurns] silent turns
     * in a row, or cancellation. A completed turn or a barge-in continues with the next listen.
     */
    suspend fun runContinuous(
        maxIdleTurns: Int = DEFAULT_MAX_IDLE_TURNS,
        initialText: String? = null
    ): TurnOutcome {
        require(maxIdleTurns >= 1) { "maxIdleTurns must be at least 1" }
        var idle = 0
        var pending = initialText
        while (true) {
            val outcome = turn(pending)
            pending = null
            when (outcome) {
                is TurnOutcome.Completed -> {
                    idle = 0
                    if (postSpeechPauseMs > 0) delay(postSpeechPauseMs)
                }
                is TurnOutcome.Interrupted -> idle = 0
                is TurnOutcome.ListenFailed -> {
                    if (!outcome.error.isSilence()) return outcome
                    idle++
                    if (idle >= maxIdleTurns) return outcome
                }
                else -> return outcome
            }
        }
    }

    private suspend fun runTurn(initialText: String?): TurnOutcome {
        val voice = settings.settings.first()

        val heard: String
        if (initialText != null) {
            heard = initialText.trim()
            if (heard.isEmpty()) return listenFailed(VoiceError.NoMatch)
        } else {
            if (!permissions.isGranted(AppPermission.MICROPHONE)) {
                return listenFailed(VoiceError.PermissionDenied)
            }
            machine.dispatch(VoiceEvent.ListenStarted)
            val result = stt.listenOnce(voice.language.tag) { _partialText.value = it }
            heard = when (result) {
                is VoiceResult.Failure -> return listenFailed(result.error)
                is VoiceResult.Success -> result.value.trim()
            }
            if (heard.isEmpty()) return listenFailed(VoiceError.NoMatch)
        }

        _lastHeard.value = heard
        machine.dispatch(VoiceEvent.ThinkingStarted)

        return when (val outcome = engine.send(_chatId.value, heard)) {
            is ChatOutcome.Replied -> {
                _chatId.value = outcome.chatId
                speakReply(heard, outcome.routed, saved = true)
            }
            is ChatOutcome.ReplyNotSaved -> {
                _chatId.value = outcome.chatId
                speakReply(heard, outcome.routed, saved = false)
            }
            is ChatOutcome.AiFailed -> {
                _chatId.value = outcome.chatId
                machine.dispatch(
                    VoiceEvent.Failed(AssistantFailed(outcome.error.userMessage, outcome.error.retryable))
                )
                TurnOutcome.AiFailed(heard, outcome.error)
            }
            is ChatOutcome.StorageFailed -> {
                machine.dispatch(VoiceEvent.Failed(AssistantFailed(outcome.message, false)))
                TurnOutcome.StorageFailed(outcome.message)
            }
            is ChatOutcome.Rejected -> listenFailed(VoiceError.NoMatch)
        }
    }

    private suspend fun speakReply(heard: String, routed: RoutedResponse, saved: Boolean): TurnOutcome {
        val speakable = SpeechText.forSpeech(routed.response.text)
        machine.dispatch(VoiceEvent.SpeakingStarted)
        if (interruptRequested) {
            machine.dispatch(VoiceEvent.Interrupted)
            return TurnOutcome.Interrupted(heard)
        }
        return when (val result = output.speak(speakable)) {
            is VoiceResult.Success -> {
                machine.dispatch(VoiceEvent.SpeakingFinished)
                TurnOutcome.Completed(heard, routed, result.value, saved)
            }
            is VoiceResult.Failure -> when {
                result.error == VoiceError.Interrupted && interruptRequested -> {
                    machine.dispatch(VoiceEvent.Interrupted)
                    TurnOutcome.Interrupted(heard)
                }
                result.error == VoiceError.Interrupted -> {
                    machine.dispatch(VoiceEvent.Cancelled)
                    TurnOutcome.Stopped
                }
                else -> {
                    machine.dispatch(VoiceEvent.Failed(result.error))
                    TurnOutcome.SpeechFailed(heard, routed, result.error)
                }
            }
        }
    }

    private fun listenFailed(error: VoiceError): TurnOutcome {
        if (error.isSilence()) {
            machine.dispatch(VoiceEvent.Reset)
        } else {
            machine.dispatch(VoiceEvent.Failed(error))
        }
        return TurnOutcome.ListenFailed(error)
    }

    companion object {
        const val DEFAULT_MAX_IDLE_TURNS = 2
        const val DEFAULT_POST_SPEECH_PAUSE_MS = 400L
    }
}
