package com.zelnix.ai.domain.voice

import com.zelnix.ai.domain.model.ai.ModelNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceSettingsTest {

    @Test
    fun voiceIdsAcceptOnlyASafeCharacterSet() {
        assertTrue(VoiceIds.isValid("abc123"))
        assertTrue(VoiceIds.isValid("AbC_-9"))
        assertTrue(VoiceIds.isValid("x".repeat(VoiceIds.MAX_LENGTH)))
        assertFalse(VoiceIds.isValid(""))
        assertFalse(VoiceIds.isValid("a b"))
        assertFalse(VoiceIds.isValid("../x"))
        assertFalse(VoiceIds.isValid("a/b"))
        assertFalse(VoiceIds.isValid("a?b=c"))
        assertFalse(VoiceIds.isValid("é"))
        assertFalse(VoiceIds.isValid("x".repeat(VoiceIds.MAX_LENGTH + 1)))
    }

    @Test
    fun speechRateValidationAndClamping() {
        assertTrue(SpeechRates.isValid(1.0f))
        assertTrue(SpeechRates.isValid(0.5f))
        assertTrue(SpeechRates.isValid(2.0f))
        assertFalse(SpeechRates.isValid(0.49f))
        assertFalse(SpeechRates.isValid(2.01f))
        assertFalse(SpeechRates.isValid(Float.NaN))
        assertEquals(2.0f, SpeechRates.clamp(9f), 0f)
        assertEquals(0.5f, SpeechRates.clamp(0f), 0f)
        assertEquals(1.0f, SpeechRates.clamp(Float.NaN), 0f)
    }

    @Test
    fun languageTagsAndLookup() {
        assertNull(VoiceLanguage.SYSTEM.tag)
        assertEquals("hi-IN", VoiceLanguage.HINDI.tag)
        assertEquals("en-IN", VoiceLanguage.ENGLISH_INDIA.tag)
        assertEquals(VoiceLanguage.HINDI, VoiceLanguage.fromName("HINDI"))
        assertNull(VoiceLanguage.fromName("nope"))
        assertNull(VoiceLanguage.fromName(null))
    }

    @Test
    fun providerLookup() {
        assertEquals(VoiceProviderId.ELEVENLABS, VoiceProviderId.fromName("ELEVENLABS"))
        assertNull(VoiceProviderId.fromName("x"))
    }

    @Test
    fun defaultsAreSafe() {
        val defaults = VoiceSettings()
        assertEquals(VoiceProviderId.ANDROID_TTS, defaults.provider)
        assertEquals(VoiceLanguage.SYSTEM, defaults.language)
        assertEquals("", defaults.cloudVoiceId)
        assertTrue(ModelNames.isValid(defaults.cloudModel))
        assertTrue(SpeechRates.isValid(defaults.speechRate))
    }
}
