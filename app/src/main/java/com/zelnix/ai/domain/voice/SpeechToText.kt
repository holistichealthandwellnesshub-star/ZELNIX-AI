package com.zelnix.ai.domain.voice

/** Listens for one spoken phrase. Cancelling the coroutine stops the microphone. */
interface SpeechToText {
    fun isAvailable(): Boolean

    /**
     * Caller must already hold microphone permission. onPartial is called on the main thread.
     * languageTag is a BCP-47 tag such as en-US or hi-IN, or null for the phone default.
     */
    suspend fun listenOnce(
        languageTag: String?,
        onPartial: (String) -> Unit = {}
    ): VoiceResult<String>
}
