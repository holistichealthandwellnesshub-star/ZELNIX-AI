package com.zelnix.ai.domain.model.ai

/**
 * A real reply plus how it was obtained. When [fellBackFrom] is not null, the selected provider
 * failed with [primaryError] and [response] came from a different provider. Show this to the user.
 */
data class RoutedResponse(
    val response: AiResponse,
    val fellBackFrom: AiProviderId? = null,
    val primaryError: AiError? = null
) {
    val usedFallback: Boolean get() = fellBackFrom != null
}
