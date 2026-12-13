package com.zelnix.ai.data.remote.elevenlabs

import com.zelnix.ai.data.remote.AiErrorMapper
import com.zelnix.ai.data.remote.ApiKeyFormat
import com.zelnix.ai.data.remote.NetworkFactory
import com.zelnix.ai.data.remote.rawErrorBody
import com.zelnix.ai.domain.voice.CloudSpeechClient
import com.zelnix.ai.domain.voice.VoiceError
import com.zelnix.ai.domain.voice.VoiceIds
import com.zelnix.ai.domain.voice.VoiceResult
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.InterruptedIOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.OkHttpClient

/**
 * ElevenLabs text-to-speech. The text you speak is sent to ElevenLabs. The API key goes in a
 * header, never in the URL, and error text is scrubbed of it before it reaches the screen.
 */
class ElevenLabsClient(
    baseUrl: String = DEFAULT_BASE_URL,
    okHttpClient: OkHttpClient = NetworkFactory.defaultOkHttpClient()
) : CloudSpeechClient {

    private val api: ElevenLabsApi =
        NetworkFactory.retrofit(baseUrl, okHttpClient).create(ElevenLabsApi::class.java)

    override suspend fun synthesize(
        apiKey: String,
        voiceId: String,
        model: String,
        text: String
    ): VoiceResult<ByteArray> {
        val key = apiKey.trim()
        if (key.isEmpty()) return VoiceResult.Failure(VoiceError.CloudNotConfigured)
        if (!ApiKeyFormat.isPlausible(key)) return VoiceResult.Failure(VoiceError.CloudUnauthorized)
        if (!VoiceIds.isValid(voiceId)) {
            return VoiceResult.Failure(VoiceError.CloudRejected("The voice ID is not valid."))
        }
        if (model.isBlank()) {
            return VoiceResult.Failure(VoiceError.CloudRejected("No model selected."))
        }
        if (text.isBlank()) return VoiceResult.Failure(VoiceError.NothingToSpeak)

        return safeCloudCall {
            val response = api.synthesize(
                voiceId = voiceId,
                apiKey = key,
                outputFormat = OUTPUT_FORMAT,
                body = ElevenLabsRequest(text = text, modelId = model.trim())
            )
            if (!response.isSuccessful) {
                val detail = cloudErrorDetail(rawErrorBody(response))
                return@safeCloudCall VoiceResult.Failure(
                    ElevenLabsErrors.fromHttp(response.code(), detail, key)
                )
            }
            val body = response.body()
                ?: return@safeCloudCall VoiceResult.Failure(VoiceError.CloudInvalidAudio)
            val bytes = readBounded(body.byteStream(), MAX_AUDIO_BYTES)
            if (bytes == null || bytes.isEmpty()) {
                VoiceResult.Failure(VoiceError.CloudInvalidAudio)
            } else {
                VoiceResult.Success(bytes)
            }
        }
    }

    private suspend fun safeCloudCall(
        block: suspend () -> VoiceResult<ByteArray>
    ): VoiceResult<ByteArray> = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: SerializationException) {
        VoiceResult.Failure(VoiceError.CloudInvalidAudio)
    } catch (e: InterruptedIOException) {
        VoiceResult.Failure(VoiceError.CloudTimeout)
    } catch (e: IOException) {
        VoiceResult.Failure(VoiceError.CloudNoConnection)
    } catch (e: Exception) {
        VoiceResult.Failure(VoiceError.Unknown(null))
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.elevenlabs.io/"
        const val OUTPUT_FORMAT = "mp3_44100_128"
        const val MAX_AUDIO_BYTES = 25 * 1024 * 1024
    }
}

internal object ElevenLabsErrors {

    // Providers sometimes report a used-up quota with a 401, so the message text is checked first.
    // This is a heuristic based on the words in the provider's message.
    private val quotaWords = listOf("quota", "character limit", "characters remaining", "credits")

    fun fromHttp(code: Int, detail: String?, apiKey: String): VoiceError {
        val clean = detail?.let { AiErrorMapper.sanitize(it, apiKey) }?.takeIf { it.isNotBlank() }
        val lower = clean?.lowercase().orEmpty()
        return when {
            quotaWords.any { it in lower } -> VoiceError.CloudRateLimited
            code == 401 || code == 403 -> VoiceError.CloudUnauthorized
            code == 429 -> VoiceError.CloudRateLimited
            code in 500..599 -> VoiceError.CloudServerError(code)
            else -> VoiceError.CloudRejected(clean)
        }
    }
}

/** Reads the provider's error message from {"detail": "..."} or {"detail": {"message": "..."}}. */
internal fun cloudErrorDetail(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val root = try {
        NetworkFactory.json.parseToJsonElement(raw)
    } catch (e: SerializationException) {
        return null
    } catch (e: IllegalArgumentException) {
        return null
    }
    val detail = (root as? JsonObject)?.get("detail") ?: return null
    return when (detail) {
        is JsonPrimitive -> detail.contentOrNull
        is JsonObject -> (detail["message"] as? JsonPrimitive)?.contentOrNull
        else -> null
    }
}

/** Reads a stream fully, or returns null if it holds more than [maxBytes]. */
internal fun readBounded(input: InputStream, maxBytes: Int): ByteArray? {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    var total = 0
    input.use { stream ->
        while (true) {
            val read = stream.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
    }
    return out.toByteArray()
}
