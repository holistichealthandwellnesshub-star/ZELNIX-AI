package com.zelnix.ai.data.remote.gemini

import kotlinx.serialization.Serializable

@Serializable
internal data class GeminiGenerateRequest(
    val contents: List<GeminiContent>,
    val systemInstruction: GeminiContent? = null,
    val generationConfig: GeminiGenerationConfig? = null
)

@Serializable
internal data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart> = emptyList()
)

@Serializable
internal data class GeminiPart(val text: String? = null)

@Serializable
internal data class GeminiGenerationConfig(val temperature: Double? = null)

@Serializable
internal data class GeminiGenerateResponse(
    val candidates: List<GeminiCandidate> = emptyList(),
    val promptFeedback: GeminiPromptFeedback? = null
)

@Serializable
internal data class GeminiCandidate(
    val content: GeminiContent? = null,
    val finishReason: String? = null
)

@Serializable
internal data class GeminiPromptFeedback(val blockReason: String? = null)

@Serializable
internal data class GeminiModelsResponse(val models: List<GeminiModelEntry> = emptyList())

@Serializable
internal data class GeminiModelEntry(
    val name: String,
    val supportedGenerationMethods: List<String> = emptyList()
)

@Serializable
internal data class GeminiErrorEnvelope(val error: GeminiErrorBody? = null)

@Serializable
internal data class GeminiErrorBody(val message: String? = null)
