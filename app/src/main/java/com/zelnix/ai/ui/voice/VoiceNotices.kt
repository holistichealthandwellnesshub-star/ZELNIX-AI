package com.zelnix.ai.ui.voice

import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.core.UiMessage
import com.zelnix.ai.domain.voice.SpokenResult
import com.zelnix.ai.domain.voice.TurnOutcome
import com.zelnix.ai.domain.voice.VoiceError
import com.zelnix.ai.domain.voice.VoiceResult
import com.zelnix.ai.domain.voice.VoiceState
import com.zelnix.ai.domain.voice.isSilence

/** Turns what really happened into short messages for the screen. Never contains an API key. */
object VoiceNotices {

    fun forOutcome(outcome: TurnOutcome, mode: VoiceMode): UiMessage? = when (outcome) {
        is TurnOutcome.Completed -> completed(outcome)
        is TurnOutcome.SpeechFailed -> UiMessage(
            "The reply is in the chat but could not be spoken. ${outcome.error.userMessage}",
            MessageKind.ERROR
        )
        is TurnOutcome.ListenFailed -> listenFailed(outcome.error, mode)
        is TurnOutcome.AiFailed -> UiMessage(
            "${outcome.error.userMessage} Your message is saved in the chat.",
            MessageKind.ERROR
        )
        is TurnOutcome.StorageFailed -> UiMessage(outcome.message, MessageKind.ERROR)
        is TurnOutcome.Interrupted -> null
        TurnOutcome.Stopped -> UiMessage(
            "Speech stopped, for example because another app took over the audio.",
            MessageKind.INFO
        )
        TurnOutcome.Busy -> UiMessage(
            "Voice is already in use. Try again in a moment.",
            MessageKind.WARNING
        )
    }

    fun forPreview(result: VoiceResult<SpokenResult>): UiMessage = when (result) {
        is VoiceResult.Success -> {
            val spoken = result.value
            if (spoken.usedFallback) {
                UiMessage(
                    "ElevenLabs could not be used (${spoken.cloudError?.userMessage}), " +
                        "so the phone voice spoke instead.",
                    MessageKind.WARNING
                )
            } else {
                UiMessage("Spoken with ${spoken.provider.displayName}.", MessageKind.SUCCESS)
            }
        }
        is VoiceResult.Failure ->
            if (result.error == VoiceError.Interrupted) {
                UiMessage("Preview stopped.", MessageKind.INFO)
            } else {
                UiMessage(result.error.userMessage, MessageKind.ERROR)
            }
    }

    fun statusLine(state: VoiceState, partialText: String): String = when (state) {
        VoiceState.IDLE -> "Tap Talk and speak."
        VoiceState.LISTENING -> partialText.ifBlank { "Listening..." }
        VoiceState.THINKING -> "Thinking..."
        VoiceState.SPEAKING -> "Speaking..."
        VoiceState.INTERRUPTED -> "Interrupted."
        VoiceState.ERROR -> "Something went wrong."
    }

    private fun completed(outcome: TurnOutcome.Completed): UiMessage? {
        val lines = buildList {
            outcome.routed.fellBackFrom?.let {
                add(
                    "Answered by ${outcome.routed.response.provider.displayName} " +
                        "because ${it.displayName} failed."
                )
            }
            if (outcome.spoken.usedFallback) {
                add(
                    "ElevenLabs failed (${outcome.spoken.cloudError?.userMessage}), " +
                        "so the phone voice spoke the reply."
                )
            }
            if (!outcome.saved) add("The reply could not be saved to the chat.")
        }
        return if (lines.isEmpty()) null else UiMessage(lines.joinToString(" "), MessageKind.WARNING)
    }

    private fun listenFailed(error: VoiceError, mode: VoiceMode): UiMessage =
        when {
            mode == VoiceMode.CONTINUOUS && error.isSilence() -> UiMessage(
                "The conversation ended after a pause. Tap Talk or Keep talking to continue.",
                MessageKind.INFO
            )
            error.isSilence() -> UiMessage(error.userMessage, MessageKind.INFO)
            else -> UiMessage(error.userMessage, MessageKind.ERROR)
        }
}
