package com.zelnix.ai.domain.model.chat

/** Roles that are stored in chat history. System prompts are never stored. */
enum class ChatRole {
    USER,
    ASSISTANT;

    companion object {
        /** Returns the role with the given enum [name], or null if unknown. */
        fun fromName(name: String?): ChatRole? = entries.firstOrNull { it.name == name }
    }
}
