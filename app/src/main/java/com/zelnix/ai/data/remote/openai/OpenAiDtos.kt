package com.zelnix.ai.data.remote.openai

import kotlinx.serialization.Serializable

@Serializable
internal data class OpenAiChatRequest(
    val model: String,
    val messages: List<OpenAiMessage>,
    val temperature: Double? = null
)

@Serializable
internal data class OpenAiMessage(val role: String, val content: String)

@Serializable
internal data class OpenAiChatResponse(
    val model: String? = null,
    val choices: List<OpenAiChoice> = emptyList()
)

@Serializable
internal data class OpenAiChoice(val message: OpenAiResponseMessage? = null)

@Serializable
internal data class OpenAiResponseMessage(val content: String? = null)

@Serializable
internal data class OpenAiModelsResponse(val data: List<OpenAiModelEntry> = emptyList())

@Serializable
internal data class OpenAiModelEntry(val id: String)

@Serializable
internal data class OpenAiErrorEnvelope(val error: OpenAiErrorBody? = null)

@Serializable
internal data class OpenAiErrorBody(val message: String? = null)
