package com.zelnix.ai.domain.voice

/** User-configurable voice behavior. API credentials are deliberately not part of this model. */
data class VoiceSettings(
    val languageTag: String = "en-IN",
    val speechRate: Float = 1.0f,
    val provider: VoiceProvider = VoiceProvider.ANDROID,
    val elevenLabsVoiceId: String = ""
) {
    fun validated(): VoiceSettings = copy(
        languageTag = languageTag.trim().takeIf { it.isNotEmpty() } ?: "en-IN",
        speechRate = speechRate.coerceIn(MIN_SPEECH_RATE, MAX_SPEECH_RATE),
        elevenLabsVoiceId = elevenLabsVoiceId.trim().take(MAX_VOICE_ID_LENGTH)
    )

    companion object {
        const val MIN_SPEECH_RATE = 0.5f
        const val MAX_SPEECH_RATE = 2.0f
        const val MAX_VOICE_ID_LENGTH = 128
    }
}

enum class VoiceProvider { ANDROID, ELEVENLABS }

sealed interface VoiceSettingsResult {
    data object Saved : VoiceSettingsResult
    data class Failed(val message: String) : VoiceSettingsResult
}
