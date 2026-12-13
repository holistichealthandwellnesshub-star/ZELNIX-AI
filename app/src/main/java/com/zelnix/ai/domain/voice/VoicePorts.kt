package com.zelnix.ai.domain.voice

/** Cloud text-to-speech. The key is passed per call, so the client never stores it. */
interface CloudSpeechClient {
    /** Returns encoded audio (MP3) for [text]. Never returns invented audio. */
    suspend fun synthesize(
        apiKey: String,
        voiceId: String,
        model: String,
        text: String
    ): VoiceResult<ByteArray>
}

/** Plays encoded audio from memory. One clip at a time. */
interface AudioPlayer {
    /** Returns when the clip ends. Cancelling the coroutine, or [stop], ends it early. */
    suspend fun play(audio: ByteArray): VoiceResult<Unit>

    /** Stops the current clip. The suspended [play] returns [VoiceError.Interrupted]. */
    fun stop()
}

/** Audio focus, so speech does not talk over a call and pauses other media politely. */
interface AudioFocusPort {
    /** Returns true if granted. [onLost] is called if focus is later taken away. */
    fun acquire(onLost: () -> Unit): Boolean

    fun release()
}
