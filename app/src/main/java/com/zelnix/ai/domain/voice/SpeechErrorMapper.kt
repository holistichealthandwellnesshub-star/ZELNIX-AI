package com.zelnix.ai.domain.voice

/** Maps Android SpeechRecognizer numeric error codes without Android dependencies. */
object SpeechErrorMapper {
    fun fromCode(code: Int): VoiceError = when (code) {
        1, 2 -> VoiceError.NetworkUnavailable
        3 -> VoiceError.AudioProblem
        4, 11 -> VoiceError.ServiceUnavailable
        6 -> VoiceError.NoSpeech
        7 -> VoiceError.NoMatch
        8, 10 -> VoiceError.Busy
        9 -> VoiceError.PermissionDenied
        12, 13 -> VoiceError.LanguageUnsupported(null)
        else -> VoiceError.Unknown(code)
    }
}
