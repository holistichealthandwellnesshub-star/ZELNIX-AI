package com.zelnix.ai.domain.model.chat

/** One conversation. Times are epoch milliseconds. */
data class ChatSession(
    val id: Long,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long
)
