package com.zelnix.ai.domain.voice

/** Speaks text aloud. One utterance at a time. */
interface TextToSpeechPort {

    /** True if a text-to-speech engine started successfully. */
    suspend fun isAvailable(): Boolean

    /**
     * Speaks [text] and returns when it finishes. Cancelling the coroutine stops speech.
     * Returns [VoiceError.Interrupted] if [stop] was called while speaking.
     * [rate] is 1.0 for normal speed.
     */
    suspend fun speak(text: String, languageTag: String?, rate: Float): VoiceResult<Unit>

    /** Stops any speech immediately. */
    fun stop()

    /** Releases the engine. It is recreated on the next [speak]. */
    fun shutdown()
}
