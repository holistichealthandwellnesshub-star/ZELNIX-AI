package com.zelnix.ai.ui.voice

import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.domain.model.ai.AiError
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiResponse
import com.zelnix.ai.domain.model.ai.RoutedResponse
import com.zelnix.ai.domain.voice.SpokenResult
import com.zelnix.ai.domain.voice.TurnOutcome
import com.zelnix.ai.domain.voice.VoiceError
import com.zelnix.ai.domain.voice.VoiceProviderId
import com.zelnix.ai.domain.voice.VoiceResult
import com.zelnix.ai.domain.voice.VoiceState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceNoticesTest {

    private val response = AiResponse("Hi", AiProviderId.OPENAI, "gpt-x")
    private val plain = RoutedResponse(response)

    private fun completed(
        routed: RoutedResponse = plain,
        spoken: SpokenResult = SpokenResult(VoiceProviderId.ANDROID_TTS),
        saved: Boolean = true
    ) = TurnOutcome.Completed("hello", routed, spoken, saved)

    @Test
    fun aCleanTurnNeedsNoMessage() {
        assertNull(VoiceNotices.forOutcome(completed(), VoiceMode.SINGLE))
    }

    @Test
    fun anAiFallbackIsNamed() {
        val routed = RoutedResponse(
            AiResponse("Hi", AiProviderId.GEMINI, "g"),
            fellBackFrom = AiProviderId.OPENAI,
            primaryError = AiError.Timeout
        )
        val message = VoiceNotices.forOutcome(completed(routed = routed), VoiceMode.SINGLE)!!
        assertEquals(MessageKind.WARNING, message.kind)
        assertTrue(message.text.contains("Google Gemini"))
        assertTrue(message.text.contains("OpenAI"))
    }

    @Test
    fun aSpeechFallbackAndAnUnsavedReplyAreBothReported() {
        val spoken = SpokenResult(
            VoiceProviderId.ANDROID_TTS,
            fellBackFrom = VoiceProviderId.ELEVENLABS,
            cloudError = VoiceError.CloudTimeout
        )
        val message = VoiceNotices.forOutcome(completed(spoken = spoken, saved = false), VoiceMode.SINGLE)!!
        assertTrue(message.text.contains("ElevenLabs failed"))
        assertTrue(message.text.contains("could not be saved"))
    }

    @Test
    fun silenceIsInformationNotAnError() {
        val message = VoiceNotices.forOutcome(
            TurnOutcome.ListenFailed(VoiceError.NoSpeech),
            VoiceMode.SINGLE
        )!!
        assertEquals(MessageKind.INFO, message.kind)
    }

    @Test
    fun silenceInContinuousModeSaysTheConversationEnded() {
        val message = VoiceNotices.forOutcome(
            TurnOutcome.ListenFailed(VoiceError.NoSpeech),
            VoiceMode.CONTINUOUS
        )!!
        assertTrue(message.text.contains("ended after a pause"))
    }

    @Test
    fun realListeningFailuresAreErrors() {
        val message = VoiceNotices.forOutcome(
            TurnOutcome.ListenFailed(VoiceError.PermissionDenied),
            VoiceMode.SINGLE
        )!!
        assertEquals(MessageKind.ERROR, message.kind)
        assertEquals(VoiceError.PermissionDenied.userMessage, message.text)
    }

    @Test
    fun anAiFailureSaysTheMessageIsSaved() {
        val message = VoiceNotices.forOutcome(
            TurnOutcome.AiFailed("hi", AiError.NotConfigured(AiProviderId.OPENAI)),
            VoiceMode.SINGLE
        )!!
        assertEquals(MessageKind.ERROR, message.kind)
        assertTrue(message.text.contains("saved in the chat"))
    }

    @Test
    fun aSpeechFailureSaysTheReplyIsInTheChat() {
        val message = VoiceNotices.forOutcome(
            TurnOutcome.SpeechFailed("hi", plain, VoiceError.TtsFailed),
            VoiceMode.SINGLE
        )!!
        assertTrue(message.text.contains("in the chat"))
    }

    @Test
    fun interruptedNeedsNoMessageAndStoppedAndBusyDo() {
        assertNull(VoiceNotices.forOutcome(TurnOutcome.Interrupted("x"), VoiceMode.SINGLE))
        assertNotNull(VoiceNotices.forOutcome(TurnOutcome.Stopped, VoiceMode.SINGLE))
        assertEquals(
            MessageKind.WARNING,
            VoiceNotices.forOutcome(TurnOutcome.Busy, VoiceMode.SINGLE)!!.kind
        )
    }

    @Test
    fun previewMessages() {
        val ok = VoiceNotices.forPreview(
            VoiceResult.Success(SpokenResult(VoiceProviderId.ELEVENLABS))
        )
        assertEquals(MessageKind.SUCCESS, ok.kind)
        assertTrue(ok.text.contains("ElevenLabs"))

        val fallback = VoiceNotices.forPreview(
            VoiceResult.Success(
                SpokenResult(VoiceProviderId.ANDROID_TTS, VoiceProviderId.ELEVENLABS, VoiceError.CloudUnauthorized)
            )
        )
        assertEquals(MessageKind.WARNING, fallback.kind)
        assertTrue(fallback.text.contains(VoiceError.CloudUnauthorized.userMessage))

        assertEquals(
            MessageKind.INFO,
            VoiceNotices.forPreview(VoiceResult.Failure(VoiceError.Interrupted)).kind
        )
        assertEquals(
            MessageKind.ERROR,
            VoiceNotices.forPreview(VoiceResult.Failure(VoiceError.TtsUnavailable)).kind
        )
    }

    @Test
    fun statusLines() {
        assertEquals("Tap Talk and speak.", VoiceNotices.statusLine(VoiceState.IDLE, ""))
        assertEquals("Listening...", VoiceNotices.statusLine(VoiceState.LISTENING, "  "))
        assertEquals("what is", VoiceNotices.statusLine(VoiceState.LISTENING, "what is"))
        assertEquals("Thinking...", VoiceNotices.statusLine(VoiceState.THINKING, ""))
        assertEquals("Speaking...", VoiceNotices.statusLine(VoiceState.SPEAKING, ""))
        assertEquals("Interrupted.", VoiceNotices.statusLine(VoiceState.INTERRUPTED, ""))
        assertEquals("Something went wrong.", VoiceNotices.statusLine(VoiceState.ERROR, ""))
    }
}
