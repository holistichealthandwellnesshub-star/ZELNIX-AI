package com.zelnix.ai.domain.voice

/** Speaks text aloud. One utterance at a time. */
interface TextToSpeechPort {
    suspend fun isAvailable(): Boolean

    /** Returns when speech finishes; cancellation or stop interrupts the utterance. */
    suspend fun speak(text: String, languageTag: String?, rate: Float): VoiceResult<Unit>

    fun stop()
    fun shutdown()
}
