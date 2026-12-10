package com.zelnix.ai.domain.chat

import com.zelnix.ai.domain.model.ai.AiMessage
import com.zelnix.ai.domain.model.ai.AiRole
import com.zelnix.ai.domain.model.chat.ChatMessage
import com.zelnix.ai.domain.model.chat.ChatRole

/**
 * Chooses which history to send. Token counts are estimates (about 3 characters per token,
 * which is conservative for English and still rough for Hindi), not the provider's real count.
 */
object ContextWindow {
    const val CHARS_PER_TOKEN = 3
    const val MESSAGE_OVERHEAD_TOKENS = 4

    fun estimateTokens(text: String): Int =
        (text.length + CHARS_PER_TOKEN - 1) / CHARS_PER_TOKEN + MESSAGE_OVERHEAD_TOKENS

    /**
     * Keeps the newest messages that fit in [maxTokens]. The newest message is always kept, even
     * if it alone is too big. The result never starts with an assistant message, and consecutive
     * messages from the same role are merged, because some providers reject both.
     */
    fun build(history: List<ChatMessage>, maxTokens: Int): List<AiMessage> {
        if (history.isEmpty()) return emptyList()

        val kept = ArrayDeque<ChatMessage>()
        var used = 0
        for (message in history.asReversed()) {
            val cost = estimateTokens(message.content)
            if (kept.isNotEmpty() && used + cost > maxTokens) break
            kept.addFirst(message)
            used += cost
        }
        return merge(kept.dropWhile { it.role == ChatRole.ASSISTANT })
    }

    private fun merge(messages: List<ChatMessage>): List<AiMessage> {
        val out = ArrayList<AiMessage>()
        for (message in messages) {
            val role = if (message.role == ChatRole.USER) AiRole.USER else AiRole.ASSISTANT
            val last = out.lastOrNull()
            if (last != null && last.role == role) {
                out[out.lastIndex] = last.copy(content = last.content + "\n\n" + message.content)
            } else {
                out.add(AiMessage(role, message.content))
            }
        }
        return out
    }
}
