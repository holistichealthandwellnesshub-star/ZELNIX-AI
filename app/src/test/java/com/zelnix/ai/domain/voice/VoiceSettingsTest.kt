package com.zelnix.ai.domain.voice

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceSettingsTest {
    @Test fun speechRateIsClampedToSupportedRange() {
        assertEquals(0.5f, VoiceSettings(speechRate = 0.1f).validated().speechRate)
        assertEquals(2.0f, VoiceSettings(speechRate = 3.0f).validated().speechRate)
    }

    @Test fun blankLanguageUsesSafeDefault() {
        assertEquals("en-IN", VoiceSettings(languageTag = "  ").validated().languageTag)
    }

    @Test fun voiceIdIsTrimmedAndBounded() {
        val result = VoiceSettings(elevenLabsVoiceId = "  voice-id  ").validated()
        assertEquals("voice-id", result.elevenLabsVoiceId)
        assertEquals(VoiceSettings.MAX_VOICE_ID_LENGTH,
            VoiceSettings(elevenLabsVoiceId = "x".repeat(200)).validated().elevenLabsVoiceId.length)
    }
}
