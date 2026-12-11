package com.zelnix.ai.domain.model.ai

enum class AiRole { SYSTEM, USER, ASSISTANT }

/** One message sent to or received from a provider. */
data class AiMessage(val role: AiRole, val content: String)
