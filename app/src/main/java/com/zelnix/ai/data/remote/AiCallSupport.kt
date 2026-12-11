package com.zelnix.ai.data.remote

import com.zelnix.ai.domain.model.ai.AiError
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiRequest
import com.zelnix.ai.domain.model.ai.AiResult
import com.zelnix.ai.domain.model.ai.AiRole
import java.io.IOException
import java.io.InterruptedIOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.Response

/** API keys must be printable ASCII without spaces, or they cannot be sent in an HTTP header. */
internal object ApiKeyFormat {
    fun isPlausible(key: String): Boolean =
        key.isNotEmpty() && key.all { it in '\u0021'..'\u007E' }
}

internal sealed interface KeyCheck {
    data class Ok(val key: String) : KeyCheck
    data class Bad(val error: AiError) : KeyCheck
}

/** Trims the key and rejects blank or malformed keys before any network call. */
internal fun checkApiKey(provider: AiProviderId, rawKey: String): KeyCheck {
    val key = rawKey.trim()
    return when {
        key.isEmpty() -> KeyCheck.Bad(AiError.NotConfigured(provider))
        !ApiKeyFormat.isPlausible(key) -> KeyCheck.Bad(AiError.Unauthorized(provider))
        else -> KeyCheck.Ok(key)
    }
}

/** Returns an error if the request cannot be sent, or null if it is fine. */
internal fun validateRequest(provider: AiProviderId, request: AiRequest): AiError? = when {
    request.model.isBlank() -> AiError.BadRequest(provider, "No model selected.")
    request.messages.none { it.role != AiRole.SYSTEM } ->
        AiError.BadRequest(provider, "There is no message to send.")
    else -> null
}

internal object AiErrorMapper {

    /** Maps an HTTP failure to a typed error. [detail] is the provider's message, if any. */
    fun fromHttp(provider: AiProviderId, httpCode: Int, detail: String?, apiKey: String): AiError {
        val clean = detail
            ?.let { sanitize(it, apiKey) }
            ?.takeIf { it.isNotBlank() }
        val lower = detail?.lowercase().orEmpty()
        return when {
            "location is not supported" in lower -> AiError.BadRequest(provider, clean)
            httpCode == 401 || httpCode == 403 -> AiError.Unauthorized(provider)
            httpCode == 400 && "api key" in lower -> AiError.Unauthorized(provider)
            httpCode == 429 -> AiError.RateLimited(provider)
            httpCode in 500..599 -> AiError.ServerError(provider, httpCode)
            else -> AiError.BadRequest(provider, clean)
        }
    }

    /** Removes the API key, flattens newlines and shortens the text. */
    fun sanitize(detail: String, apiKey: String): String {
        var text = detail.replace('\n', ' ').replace('\r', ' ').trim()
        if (apiKey.isNotBlank()) text = text.replace(apiKey, "[redacted]")
        return text.take(300)
    }
}

/** Reads the error body of a failed response without throwing. */
internal fun rawErrorBody(response: Response<*>): String? {
    val body = response.errorBody() ?: return null
    return try {
        body.string().take(4000)
    } catch (e: IOException) {
        null
    }
}

/**
 * Runs [block] and converts exceptions into typed failures.
 * Cancellation is rethrown so stopping a request works. Exception messages are never
 * shown, because they can contain request details.
 */
internal suspend fun <T> safeAiCall(
    provider: AiProviderId,
    block: suspend () -> AiResult<T>
): AiResult<T> = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (e: SerializationException) {
    AiResult.Failure(AiError.InvalidResponse(provider))
} catch (e: InterruptedIOException) {
    AiResult.Failure(AiError.Timeout)
} catch (e: IOException) {
    AiResult.Failure(AiError.NoConnection)
} catch (e: Exception) {
    AiResult.Failure(AiError.Unknown(e.javaClass.simpleName))
}
