package com.zelnix.ai.domain.voice

/** Listens for one spoken phrase. Cancelling the coroutine stops the microphone. */
interface SpeechToText {

    /** True if the phone has a speech recognition service. Says nothing about permission. */
    fun isAvailable(): Boolean

    /**
     * Listens until the user stops talking and returns the recognised text.
     * The caller must already hold the microphone permission. [onPartial] is called on the
     * main thread with partial text while the user speaks. [languageTag] is a BCP-47 tag
     * such as "en-US" or "hi-IN", or null for the phone's default.
     */
    suspend fun listenOnce(
        languageTag: String?,
        onPartial: (String) -> Unit = {}
    ): VoiceResult<String>
}
