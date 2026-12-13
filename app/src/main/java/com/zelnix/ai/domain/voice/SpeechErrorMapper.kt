package com.zelnix.ai.domain.voice

/**
 * Converts Android SpeechRecognizer error codes to [VoiceError]. Numeric codes are used so
 * this stays testable on the JVM. They match the constants in android.speech.SpeechRecognizer.
 */
object SpeechErrorMapper {
    fun fromCode(code: Int): VoiceError = when (code) {
        1, 2 -> VoiceError.NetworkUnavailable   // NETWORK_TIMEOUT, NETWORK
        3 -> VoiceError.AudioProblem            // AUDIO
        4, 11 -> VoiceError.ServiceUnavailable  // SERVER, SERVER_DISCONNECTED
        6 -> VoiceError.NoSpeech                // SPEECH_TIMEOUT
        7 -> VoiceError.NoMatch                 // NO_MATCH
        8, 10 -> VoiceError.Busy                // RECOGNIZER_BUSY, TOO_MANY_REQUESTS
        9 -> VoiceError.PermissionDenied        // INSUFFICIENT_PERMISSIONS
        12, 13 -> VoiceError.LanguageUnsupported(null) // LANGUAGE_NOT_SUPPORTED, LANGUAGE_UNAVAILABLE
        else -> VoiceError.Unknown(code)        // includes 5 (CLIENT)
    }
}
