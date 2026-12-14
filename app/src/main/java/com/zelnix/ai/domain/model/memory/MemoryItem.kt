package com.zelnix.ai.domain.model.memory

/** One saved note. A non-null [chatId] makes it a session note that belongs to that chat only. */
data class MemoryItem(
    val id: Long,
    val category: MemoryCategory,
    val content: String,
    val chatId: Long?,
    val createdAt: Long,
    val updatedAt: Long
) {
    val isSession: Boolean get() = chatId != null
}
