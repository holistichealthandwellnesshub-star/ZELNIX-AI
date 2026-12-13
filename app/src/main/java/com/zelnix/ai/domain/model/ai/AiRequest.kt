package com.zelnix.ai.domain.model.ai

/**
 * A provider-independent request.
 * [systemPrompt] is kept separate because OpenAI and Gemini send it differently.
 */
data class AiRequest(
    val model: String,
    val messages: List<AiMessage>,
    val systemPrompt: String? = null,
    val temperature: Double? = null
)

/** A real reply from a provider. Never constructed except from a successful API response. */
data class AiResponse(
    val text: String,
    val provider: AiProviderId,
    val model: String
)
