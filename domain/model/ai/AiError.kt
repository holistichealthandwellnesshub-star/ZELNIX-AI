package com.zelnix.ai.domain.model.ai

/**
 * Every way an AI call can fail. [userMessage] is safe to show on screen and never
 * contains an API key. [retryable] tells the UI whether a Retry button makes sense.
 */
sealed class AiError(val userMessage: String, val retryable: Boolean) {

    data class NotConfigured(val provider: AiProviderId) : AiError(
        "${provider.displayName} has no API key. Add one in the AI Model settings.",
        false
    )

    data object NoConnection : AiError(
        "No internet connection. Check your network and try again.",
        true
    )

    data object Timeout : AiError("The provider took too long to respond.", true)

    data class Unauthorized(val provider: AiProviderId) : AiError(
        "${provider.displayName} rejected the API key. Check or replace it.",
        false
    )

    data class RateLimited(val provider: AiProviderId) : AiError(
        "${provider.displayName} reports a rate limit or exhausted quota. " +
            "Wait and retry, or check your plan.",
        true
    )

    data class BadRequest(val provider: AiProviderId, val detail: String?) : AiError(
        "${provider.displayName} rejected the request." + (detail?.let { " $it" } ?: ""),
        false
    )

    data class ServerError(val provider: AiProviderId, val httpCode: Int) : AiError(
        "${provider.displayName} had a server error (HTTP $httpCode). Try again shortly.",
        true
    )

    data class InvalidResponse(val provider: AiProviderId) : AiError(
        "${provider.displayName} returned a response the app could not understand.",
        false
    )

    data class Unknown(val detail: String?) : AiError(
        "Something went wrong." + (detail?.let { " $it" } ?: ""),
        false
    )
}

/** Success or a typed failure. The app never turns a failure into a made-up answer. */
sealed class AiResult<out T> {
    data class Success<T>(val value: T) : AiResult<T>()
    data class Failure(val error: AiError) : AiResult<Nothing>()
}
