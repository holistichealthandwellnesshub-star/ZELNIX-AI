package com.zelnix.ai.data.local

import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.chat.ChatMessage
import com.zelnix.ai.domain.model.chat.ChatRole
import com.zelnix.ai.domain.model.chat.ChatSession

internal fun ChatEntity.toDomain() = ChatSession(id, title, createdAt, updatedAt)

/** Returns null for a row whose role is not recognised, so a bad row is skipped, not shown wrongly. */
internal fun MessageEntity.toDomain(): ChatMessage? {
    val parsedRole = ChatRole.fromName(role) ?: return null
    return ChatMessage(
        id = id,
        chatId = chatId,
        role = parsedRole,
        content = content,
        createdAt = createdAt,
        provider = AiProviderId.fromName(provider),
        model = model
    )
}
