package com.zelnix.ai.data.local

import com.zelnix.ai.domain.model.memory.MemoryCategory
import com.zelnix.ai.domain.model.memory.MemoryItem

/** Returns null for a row with an unrecognised category, so a bad row is skipped, not shown wrongly. */
internal fun MemoryEntity.toDomain(): MemoryItem? {
    val parsed = MemoryCategory.fromName(category) ?: return null
    return MemoryItem(
        id = id,
        category = parsed,
        content = content,
        chatId = chatId,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
