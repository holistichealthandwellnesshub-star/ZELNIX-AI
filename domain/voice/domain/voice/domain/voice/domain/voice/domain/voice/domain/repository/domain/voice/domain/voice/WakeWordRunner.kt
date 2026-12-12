package com.zelnix.ai.domain.voice

import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeoutOrNull

data class WakeRunnerStatus(
    val phase: Phase = Phase.STOPPED,
    val message: String? = null,
    val stopError: VoiceError? = null
) {
    enum class Phase { STOPPED, WAITING, CONVERSING }
}

/**
 * Waits for a wake phrase, then talks with the user, then waits again. It stops by itself after
 * [maxRunMillis], or when listening fails for good, and never runs two loops at once.
 * Cancelling [run] stops it.
 */
class WakeWordRunner(
    private val listener: WakeWordListener,
    private val conversation: VoiceConversation,
    private val maxRunMillis: Long = DEFAULT_MAX_RUN_MILLIS
) {
    private val active = AtomicBoolean(false)
    private val _status = MutableStateFlow(WakeRunnerStatus())
    val status: StateFlow<WakeRunnerStatus> = _status.asStateFlow()

    suspend fun run() {
        if (!active.compareAndSet(false, true)) return
        try {
            val stopError = withTimeoutOrNull(maxRunMillis) { loop() }
            _status.value = if (stopError == null) {
                WakeRunnerStatus(
                    WakeRunnerStatus.Phase.STOPPED,
                    "Stopped automatically after ${describeDuration(maxRunMillis)} to save " +
                        "battery and protect your privacy."
                )
            } else {
                WakeRunnerStatus(WakeRunnerStatus.Phase.STOPPED, stopError.userMessage, stopError)
            }
        } catch (e: CancellationException) {
            _status.value = WakeRunnerStatus(WakeRunnerStatus.Phase.STOPPED, "Stopped.")
            throw e
        } finally {
            active.set(false)
        }
    }

    /** Lets the service report that Android refused to start it. */
    fun markStartFailed(message: String) {
        _status.value = WakeRunnerStatus(WakeRunnerStatus.Phase.STOPPED, message)
    }

    private suspend fun loop(): VoiceError {
        var lastMessage: String? = null
        while (true) {
            _status.value = WakeRunnerStatus(WakeRunnerStatus.Phase.WAITING, lastMessage)
            when (val wake = listener.listenForWake()) {
                is WakeResult.Failed -> return wake.error
                is WakeResult.Detected -> {
                    _status.value = WakeRunnerStatus(WakeRunnerStatus.Phase.CONVERSING)
                    val outcome = conversation.runContinuous(
                        maxIdleTurns = 1,
                        initialText = wake.command.ifBlank { null }
                    )
                    fatalError(outcome)?.let { return it }
                    lastMessage = describe(outcome)
                    if (outcome is TurnOutcome.Busy) delay(BUSY_RETRY_MS)
                }
            }
        }
    }

    /** Errors that retrying cannot fix, so wake listening should stop. */
    private fun fatalError(outcome: TurnOutcome): VoiceError? = when (outcome) {
        is TurnOutcome.ListenFailed ->
            outcome.error.takeIf { !it.isSilence() && !it.retryable }
        is TurnOutcome.SpeechFailed ->
            outcome.error.takeIf { !it.retryable && it != VoiceError.NothingToSpeak }
        else -> null
    }

    private fun describe(outcome: TurnOutcome): String? = when (outcome) {
        is TurnOutcome.Completed ->
            if (outcome.spoken.usedFallback) "The phone voice spoke the last reply because ElevenLabs failed." else null
        is TurnOutcome.SpeechFailed -> "The last reply could not be spoken: ${outcome.error.userMessage}"
        is TurnOutcome.AiFailed -> "No answer: ${outcome.error.userMessage}"
        is TurnOutcome.StorageFailed -> outcome.message
        is TurnOutcome.ListenFailed -> if (outcome.error.isSilence()) null else outcome.error.userMessage
        is TurnOutcome.Interrupted -> null
        TurnOutcome.Stopped -> null
        TurnOutcome.Busy -> null
    }

    companion object {
        const val DEFAULT_MAX_RUN_MILLIS = 2L * 60 * 60 * 1000
        private const val BUSY_RETRY_MS = 1000L
    }
}

internal fun describeDuration(millis: Long): String {
    val minutes = millis / 60_000
    return when {
        minutes >= 60 && minutes % 60 == 0L -> {
            val hours = minutes / 60
            if (hours == 1L) "1 hour" else "$hours hours"
        }
        minutes >= 1 -> if (minutes == 1L) "1 minute" else "$minutes minutes"
        else -> "${millis / 1000} seconds"
    }
}
