package com.zelnix.ai.domain.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechErrorMapperTest {

    @Test
    fun networkCodes() {
        assertEquals(VoiceError.NetworkUnavailable, SpeechErrorMapper.fromCode(1))
        assertEquals(VoiceError.NetworkUnavailable, SpeechErrorMapper.fromCode(2))
    }

    @Test
    fun speechCodes() {
        assertEquals(VoiceError.NoSpeech, SpeechErrorMapper.fromCode(6))
        assertEquals(VoiceError.NoMatch, SpeechErrorMapper.fromCode(7))
    }

    @Test
    fun busyPermissionAndAudioCodes() {
        assertEquals(VoiceError.Busy, SpeechErrorMapper.fromCode(8))
        assertEquals(VoiceError.Busy, SpeechErrorMapper.fromCode(10))
        assertEquals(VoiceError.PermissionDenied, SpeechErrorMapper.fromCode(9))
        assertEquals(VoiceError.AudioProblem, SpeechErrorMapper.fromCode(3))
    }

    @Test
    fun serviceAndLanguageCodes() {
        assertEquals(VoiceError.ServiceUnavailable, SpeechErrorMapper.fromCode(4))
        assertEquals(VoiceError.ServiceUnavailable, SpeechErrorMapper.fromCode(11))
        assertTrue(SpeechErrorMapper.fromCode(12) is VoiceError.LanguageUnsupported)
        assertTrue(SpeechErrorMapper.fromCode(13) is VoiceError.LanguageUnsupported)
    }

    @Test
    fun unknownCodesKeepTheCode() {
        val error = SpeechErrorMapper.fromCode(99)
        assertEquals(VoiceError.Unknown(99), error)
        assertTrue(error.userMessage.contains("99"))
    }

    @Test
    fun retryFlagsMakeSense() {
        assertTrue(VoiceError.NoSpeech.retryable)
        assertTrue(VoiceError.NoMatch.retryable)
        assertTrue(VoiceError.NetworkUnavailable.retryable)
        assertEquals(false, VoiceError.PermissionDenied.retryable)
        assertEquals(false, VoiceError.RecognizerUnavailable.retryable)
        assertEquals(false, VoiceError.TtsUnavailable.retryable)
    }

    @Test
    fun everyErrorHasAReadableMessage() {
        val all = listOf(
            VoiceError.PermissionDenied, VoiceError.RecognizerUnavailable, VoiceError.NoSpeech,
            VoiceError.NoMatch, VoiceError.NetworkUnavailable, VoiceError.ServiceUnavailable,
            VoiceError.Busy, VoiceError.AudioProblem, VoiceError.LanguageUnsupported("hi-IN"),
            VoiceError.TtsUnavailable, VoiceError.TtsFailed, VoiceError.Interrupted,
            VoiceError.Unknown(null)
        )
        assertTrue(all.all { it.userMessage.isNotBlank() })
        assertTrue(VoiceError.LanguageUnsupported("hi-IN").userMessage.contains("hi-IN"))
    }
}
