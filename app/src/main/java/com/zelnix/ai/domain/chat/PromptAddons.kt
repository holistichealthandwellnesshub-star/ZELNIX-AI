package com.zelnix.ai.domain.chat

/**
 * Extra system-prompt text for one request, for example saved notes. Returning null or blank adds nothing.
 * An exception is treated as "nothing to add", so an add-on can never break a chat.
 */
fun interface PromptAddons {
    suspend fun build(chatId: Long, userText: String): String?
}
