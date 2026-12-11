package com.zelnix.ai.data.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.zelnix.ai.domain.voice.TextChunker
import com.zelnix.ai.domain.voice.TextToSpeechPort
import com.zelnix.ai.domain.voice.VoiceError
import com.zelnix.ai.domain.voice.VoiceResult
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Android built-in TTS. Only one speak call may be active at a time. */
class AndroidTextToSpeech(context: Context) : TextToSpeechPort {
    private val appContext = context.applicationContext
    private val audioFocus = AndroidAudioFocus(appContext)
    private val initLock = Mutex()
    private val speakLock = Mutex()
    @Volatile private var engine: TextToSpeech? = null

    override suspend fun isAvailable(): Boolean = engine() != null

    override suspend fun speak(
        text: String,
        languageTag: String?,
        rate: Float
    ): VoiceResult<Unit> = speakLock.withLock {
        if (text.isBlank()) return@withLock VoiceResult.Success(Unit)
        if (!audioFocus.request()) return@withLock VoiceResult.Failure(VoiceError.TtsFailed)
        try {
        val tts = engine() ?: return@withLock VoiceResult.Failure(VoiceError.TtsUnavailable)

        if (languageTag != null) {
            val result = tts.setLanguage(Locale.forLanguageTag(languageTag))
            if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                return@withLock VoiceResult.Failure(VoiceError.LanguageUnsupported(languageTag))
            }
        }
        tts.setSpeechRate(rate.coerceIn(MIN_RATE, MAX_RATE))

        val maxLen = (TextToSpeech.getMaxSpeechInputLength() - SAFETY_MARGIN).coerceAtLeast(100)
        val chunks = TextChunker.split(text, maxLen)
        if (chunks.isEmpty()) return@withLock VoiceResult.Success(Unit)

        suspendCancellableCoroutine { continuation ->
            val base = UUID.randomUUID().toString()
            val lastId = base + "-" + chunks.lastIndex

            fun finish(result: VoiceResult<Unit>) {
                if (continuation.isActive) continuation.resume(result)
            }

            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit

                override fun onDone(utteranceId: String?) {
                    if (utteranceId == lastId) finish(VoiceResult.Success(Unit))
                }

                @Deprecated("Required by the platform abstract class")
                override fun onError(utteranceId: String?) {
                    finish(VoiceResult.Failure(VoiceError.TtsFailed))
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    finish(VoiceResult.Failure(VoiceError.TtsFailed))
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    finish(VoiceResult.Failure(VoiceError.Interrupted))
                }
            })

            continuation.invokeOnCancellation { tts.stop() }
            chunks.forEachIndexed { index, chunk ->
                val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                val status = tts.speak(chunk, mode, null, "$base-$index")
                if (status == TextToSpeech.ERROR) {
                    tts.stop()
                    finish(VoiceResult.Failure(VoiceError.TtsFailed))
                    return@suspendCancellableCoroutine
                }
            }
        }
        } finally {
            audioFocus.abandon()
        }
    }

    override fun stop() {
        engine?.stop()
    }

    override fun shutdown() {
        engine?.shutdown()
        engine = null
    }

    private suspend fun engine(): TextToSpeech? = initLock.withLock {
        engine ?: createEngine().also { engine = it }
    }

    private suspend fun createEngine(): TextToSpeech? = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            val holder = arrayOfNulls<TextToSpeech>(1)
            holder[0] = TextToSpeech(appContext) { status ->
                val created = holder[0]
                if (status == TextToSpeech.SUCCESS) {
                    if (continuation.isActive) continuation.resume(created)
                } else {
                    created?.shutdown()
                    if (continuation.isActive) continuation.resume(null)
                }
            }
            continuation.invokeOnCancellation { holder[0]?.shutdown() }
        }
    }

    private companion object {
        const val MIN_RATE = 0.5f
        const val MAX_RATE = 2.0f
        const val SAFETY_MARGIN = 100
    }
}
