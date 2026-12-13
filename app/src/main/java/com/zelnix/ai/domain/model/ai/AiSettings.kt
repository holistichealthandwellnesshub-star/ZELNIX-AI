package com.zelnix.ai.domain.model.ai

/**
 * User choices for AI. [models] holds only models the user set; [modelFor] falls back to the
 * provider's suggested model, which is a hint and may be retired by the provider.
 */
data class AiSettings(
    val selectedProvider: AiProviderId = AiProviderId.OPENAI,
    val models: Map<AiProviderId, String> = emptyMap(),
    val fallbackEnabled: Boolean = false
) {
    fun modelFor(provider: AiProviderId): String =
        models[provider]?.takeIf { it.isNotBlank() } ?: provider.suggestedModel

    /** Providers other than the selected one, in declaration order. */
    fun otherProviders(): List<AiProviderId> =
        AiProviderId.entries.filter { it != selectedProvider }
}

object ModelNames {
    const val MAX_LENGTH = 100

    /** A model name must be non-empty, at most [MAX_LENGTH] characters, with no spaces or control characters. */
    fun isValid(name: String): Boolean =
        name.isNotEmpty() &&
            name.length <= MAX_LENGTH &&
            name.none { it.isWhitespace() || it.isISOControl() }
}
