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

    data object NothingToSpeak : VoiceError("There is no text to speak.", false)

    data object AudioFocusDenied : VoiceError(
        "Audio focus is unavailable. Pause other audio and try again.", true
    )

    data object CloudNotConfigured : VoiceError(
        "Add your ElevenLabs API key in voice settings before using cloud speech.", false
    )

    data object CloudUnauthorized : VoiceError(
        "The ElevenLabs API key was rejected. Check the key in voice settings.", false
    )

    data class CloudRejected(val detail: String?) : VoiceError(
        detail?.take(180)?.takeIf { it.isNotBlank() }
            ?: "The speech provider rejected this request.", false
    )

    data object CloudInvalidAudio : VoiceError(
        "The speech provider returned audio that could not be played.", true
    )

    data object CloudTimeout : VoiceError("The speech provider timed out. Try again.", true)

    data object CloudNoConnection : VoiceError(
        "Could not connect to the speech provider. Check your internet connection.", true
    )

    data object CloudRateLimited : VoiceError(
        "The speech provider limit or quota was reached. Try again later.", true
    )

    data class CloudServerError(val code: Int) : VoiceError(
        "The speech provider is temporarily unavailable (HTTP $code). Try again later.", true
    )

    data object PlaybackFailed : VoiceError(
        "The generated audio could not be played on this phone.", true
    )

    data class Unknown(val code: Int?) : VoiceError(
        "Voice failed unexpectedly" + (code?.let { " (code $it)" } ?: "") + ".", false
    )
}

/** Success or a typed failure. Voice never reports success it did not get. */
sealed class VoiceResult<out T> {
    data class Success<T>(val value: T) : VoiceResult<T>()
    data class Failure(val error: VoiceError) : VoiceResult<Nothing>()
}
