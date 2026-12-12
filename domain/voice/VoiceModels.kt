package com.zelnix.ai.domain.voice

/** Overall state of a voice interaction. Mapped to the Orb in the UI. */
enum class VoiceState { IDLE, LISTENING, THINKING, SPEAKING, INTERRUPTED, ERROR }

/**
 * Every way a voice operation can fail. [userMessage] is safe to show on screen.
 * [retryable] says whether trying again can reasonably help.
 */
sealed class VoiceError(val userMessage: String, val retryable: Boolean) {

    data object PermissionDenied : VoiceError(
        "Microphone permission is needed for voice. Allow it in the app permissions.", false
    )

    data object RecognizerUnavailable : VoiceError(
        "This phone has no speech recognition service available. Install or enable one " +
            "(for example Google) in Android settings.", false
    )

    data object NoSpeech : VoiceError("I did not hear anything. Try again.", true)

    data object NoMatch : VoiceError("I could not understand that. Try again.", true)

    data object NetworkUnavailable : VoiceError(
        "Speech recognition needs an internet connection on this phone, and none is available.", true
    )

    data object ServiceUnavailable : VoiceError(
        "The speech recognition service is not responding. Try again shortly.", true
    )

    data object Busy : VoiceError("Speech recognition is busy. Try again in a moment.", true)

    data object AudioProblem : VoiceError(
        "There was a problem with the microphone. Check that no other app is using it.", true
    )

    data class LanguageUnsupported(val tag: String?) : VoiceError(
        "This language${tag?.let { " ($it)" } ?: ""} is not available for voice on this phone.", false
    )

    data object TtsUnavailable : VoiceError(
        "No text-to-speech engine is available on this phone.", false
    )

    data object TtsFailed : VoiceError("The phone could not speak that text.", true)

    /** Speech was stopped on purpose, for example by the user speaking over it. */
    data object Interrupted : VoiceError("Speech was stopped.", false)

    data class Unknown(val code: Int?) : VoiceError(
        "Voice failed unexpectedly" + (code?.let { " (code $it)" } ?: "") + ".", false
    )
}

/** Success or a typed failure. Voice never reports success it did not get. */
sealed class VoiceResult<out T> {
    data class Success<T>(val value: T) : VoiceResult<T>()
    data class Failure(val error: VoiceError) : VoiceResult<Nothing>()
}
