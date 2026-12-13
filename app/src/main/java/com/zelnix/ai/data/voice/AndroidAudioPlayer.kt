package com.zelnix.ai.data.voice

import android.media.AudioAttributes
import android.media.MediaDataSource
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import com.zelnix.ai.domain.voice.AudioPlayer
import com.zelnix.ai.domain.voice.VoiceError
import com.zelnix.ai.domain.voice.VoiceResult
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Plays MP3 bytes straight from memory, so generated speech is never written to storage. */
class AndroidAudioPlayer : AudioPlayer {

    private val mainHandler = Handler(Looper.getMainLooper())

    /** Touched on the main thread only. */
    private var active: ActivePlayback? = null

    private class ActivePlayback(val finish: (VoiceResult<Unit>) -> Unit)

    override suspend fun play(audio: ByteArray): VoiceResult<Unit> =
        withContext(Dispatchers.Main.immediate) {
            // Only one clip at a time: an older clip is ended as interrupted.
            active?.finish?.invoke(VoiceResult.Failure(VoiceError.Interrupted))

            suspendCancellableCoroutine<VoiceResult<Unit>> { continuation ->
                val player = MediaPlayer()
                var done = false
                lateinit var playback: ActivePlayback

                val finish: (VoiceResult<Unit>) -> Unit = { result ->
                    if (!done) {
                        done = true
                        if (active === playback) active = null
                        releaseQuietly(player)
                        if (continuation.isActive) continuation.resume(result)
                    }
                }
                playback = ActivePlayback(finish)
                active = playback

                try {
                    player.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    player.setDataSource(ByteArrayMediaDataSource(audio))
                    player.setOnPreparedListener { it.start() }
                    player.setOnCompletionListener { finish(VoiceResult.Success(Unit)) }
                    player.setOnErrorListener { _, _, _ ->
                        finish(VoiceResult.Failure(VoiceError.PlaybackFailed))
                        true
                    }
                    player.prepareAsync()
                } catch (e: Exception) {
                    finish(VoiceResult.Failure(VoiceError.PlaybackFailed))
                }

                continuation.invokeOnCancellation {
                    mainHandler.post { finish(VoiceResult.Failure(VoiceError.Interrupted)) }
                }
            }
        }

    override fun stop() {
        mainHandler.post { active?.finish?.invoke(VoiceResult.Failure(VoiceError.Interrupted)) }
    }

    private fun releaseQuietly(player: MediaPlayer) {
        try {
            player.release()
        } catch (e: IllegalStateException) {
            // Already released.
        }
    }
}

/** Serves a byte array to [MediaPlayer]. */
internal class ByteArrayMediaDataSource(private val data: ByteArray) : MediaDataSource() {

    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        if (position >= data.size) return -1
        val count = minOf(size.toLong(), data.size - position).toInt()
        System.arraycopy(data, position.toInt(), buffer, offset, count)
        return count
    }

    override fun getSize(): Long = data.size.toLong()

    override fun close() {}
}
