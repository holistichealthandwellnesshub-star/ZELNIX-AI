package com.zelnix.ai.domain.voice

/** Spoken language for recognition and the phone voice. [tag] is BCP-47, or null for the phone default. */
enum class VoiceLanguage(val label: String, val tag: String?) {
    SYSTEM("Phone default", null),
    ENGLISH_US("English (US)", "en-US"),
    ENGLISH_INDIA("English (India)", "en-IN"),
    HINDI("Hindi", "hi-IN");

    companion object {
        fun fromName(name: String?): VoiceLanguage? = entries.firstOrNull { it.name == name }
    }
}

enum class VoiceProviderId(val displayName: String) {
    ANDROID_TTS("Phone voice (Android)"),
    ELEVENLABS("ElevenLabs");

    companion object {
        fun fromName(name: String?): VoiceProviderId? = entries.firstOrNull { it.name == name }
    }
}

/** ElevenLabs voice IDs are placed in a URL path, so only a strict character set is accepted. */
object VoiceIds {
    const val MAX_LENGTH = 64

    fun isValid(id: String): Boolean =
        id.isNotEmpty() && id.length <= MAX_LENGTH && id.all {
            it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '_' || it == '-'
        }
}

object SpeechRates {
    const val MIN = 0.5f
    const val MAX = 2.0f
    const val DEFAULT = 1.0f

    fun isValid(rate: Float): Boolean = !rate.isNaN() && rate in MIN..MAX

    fun clamp(rate: Float): Float = if (rate.isNaN()) DEFAULT else rate.coerceIn(MIN, MAX)
}

/**
 * User choices for voice. The ElevenLabs API key is not here: it lives in the SecretStore.
 * [speechRate] applies to the phone voice only.
 */
data class VoiceSettings(
    val language: VoiceLanguage = VoiceLanguage.SYSTEM,
    val speechRate: Float = SpeechRates.DEFAULT,
    val provider: VoiceProviderId = VoiceProviderId.ANDROID_TTS,
    val cloudVoiceId: String = "",
    val cloudModel: String = DEFAULT_CLOUD_MODEL
) {
    companion object {
        /** A suggestion only. Providers retire model names, so the user can change it. */
        const val DEFAULT_CLOUD_MODEL = "eleven_multilingual_v2"
    }
}

/** Keys under which voice secrets are stored in the SecretStore. */
object VoiceSecrets {
    const val ELEVENLABS_KEY = "voice_key_elevenlabs"
}
