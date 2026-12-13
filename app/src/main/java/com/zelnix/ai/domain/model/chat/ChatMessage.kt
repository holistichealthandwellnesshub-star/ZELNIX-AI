package com.zelnix.ai.domain.model.chat

import com.zelnix.ai.domain.model.ai.AiProviderId

/**
 * One stored message. [provider] and [model] are set only on assistant messages and
 * record which provider really produced the reply.
 */
data class ChatMessage(
    val id: Long,
    val chatId: Long,
    val role: ChatRole,
    val content: String,
    val createdAt: Long,
    val provider: AiProviderId? = null,
    val model: String? = null
)
