package com.zelnix.ai.domain.model.ai

/**
 * Supported AI providers.
 *
 * [suggestedModel] is only a starting value the user can edit. Provider model names change,
 * so Batch 3 adds a real "list models" call and nothing here is treated as a guaranteed model.
 * [secretKey] is the key under which this provider's API key is stored in the SecretStore.
 */
enum class AiProviderId(
    val displayName: String,
    val secretKey: String,
    val suggestedModel: String
) {
    OPENAI("OpenAI", "provider_key_openai", "gpt-4o-mini"),
    GEMINI("Google Gemini", "provider_key_gemini", "gemini-2.0-flash");

    companion object {
        /** Returns the provider with the given enum [name], or null if unknown. */
        fun fromName(name: String?): AiProviderId? = entries.firstOrNull { it.name == name }
    }
}
