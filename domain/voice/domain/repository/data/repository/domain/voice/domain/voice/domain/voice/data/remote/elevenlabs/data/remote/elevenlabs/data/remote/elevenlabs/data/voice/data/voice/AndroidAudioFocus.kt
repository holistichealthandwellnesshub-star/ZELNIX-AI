package com.zelnix.ai.data.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import com.zelnix.ai.domain.voice.AudioFocusPort

/**
 * Requests transient audio focus while the assistant speaks: other media pauses and resumes
 * afterwards. It is refused during a call. A permanent or transient loss calls [acquire]'s onLost.
 */
class AndroidAudioFocus(context: Context) : AudioFocusPort {

    private val audioManager =
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var request: AudioFocusRequest? = null

    @Synchronized
    override fun acquire(onLost: () -> Unit): Boolean {
        release()
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val newRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener(
                { change ->
                    if (change == AudioManager.AUDIOFOCUS_LOSS ||
                        change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                    ) {
                        onLost()
                    }
                },
                mainHandler
            )
            .build()
        val granted =
            audioManager.requestAudioFocus(newRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        request = if (granted) newRequest else null
        return granted
    }

    @Synchronized
    override fun release() {
        request?.let { audioManager.abandonAudioFocusRequest(it) }
        request = null
    }
}
