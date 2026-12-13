package com.zelnix.ai.data.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.zelnix.ai.domain.voice.SpeechErrorMapper
import com.zelnix.ai.domain.voice.SpeechToText
import com.zelnix.ai.domain.voice.VoiceError
import com.zelnix.ai.domain.voice.VoiceResult
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * Android built-in recognizer. On many phones audio is sent to Google's or the
 * manufacturer's speech service; internet may be required and on-device operation is not assured.
 */
class AndroidSpeechToText(context: Context) : SpeechToText {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun isAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appContext)

    override suspend fun listenOnce(
        languageTag: String?,
        onPartial: (String) -> Unit
    ): VoiceResult<String> {
        if (!isAvailable()) {
            return VoiceResult.Failure(VoiceError.RecognizerUnavailable)
        }

        return withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { continuation ->
                val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
                var finished = false

                fun finish(result: VoiceResult<String>) {
                    if (finished) return
                    finished = true
                    recognizer.destroy()
                    if (continuation.isActive) continuation.resume(result)
                }

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) = Unit
                    override fun onBeginningOfSpeech() = Unit
                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() = Unit
                    override fun onEvent(eventType: Int, params: Bundle?) = Unit

                    override fun onPartialResults(partialResults: Bundle?) {
                        if (!finished) firstResult(partialResults)?.let(onPartial)
                    }

                    override fun onResults(results: Bundle?) {
                        val text = firstResult(results)
                        finish(
                            if (text != null) VoiceResult.Success(text)
                            else VoiceResult.Failure(VoiceError.NoMatch)
                        )
                    }

                    override fun onError(error: Int) {
                        finish(VoiceResult.Failure(SpeechErrorMapper.fromCode(error)))
                    }
                })

                continuation.invokeOnCancellation {
                    mainHandler.post {
                        if (!finished) {
                            finished = true
                            recognizer.cancel()
                            recognizer.destroy()
                        }
                    }
                }
                try {
                    recognizer.startListening(buildIntent(languageTag))
                } catch (e: SecurityException) {
                    finish(VoiceResult.Failure(VoiceError.PermissionDenied))
                } catch (e: IllegalStateException) {
                    finish(VoiceResult.Failure(VoiceError.Busy))
                } catch (e: RuntimeException) {
                    finish(VoiceResult.Failure(VoiceError.ServiceUnavailable))
                }
            }
        }
    }

    private fun buildIntent(languageTag: String?): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            if (languageTag != null) putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
        }

    private fun firstResult(bundle: Bundle?): String? =
        bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull()
            ?.takeIf { it.isNotBlank() }
}
