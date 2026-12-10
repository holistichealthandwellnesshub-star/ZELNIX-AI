package com.zelnix.ai.domain.repository

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.chat.ChatMessage
import com.zelnix.ai.domain.model.chat.ChatRole
import com.zelnix.ai.domain.model.chat.ChatSession
import kotlinx.coroutines.flow.Flow

/** Chat history storage. Flows can throw on storage errors, so collectors must handle that. */
interface ChatRepository {

    /** All chats, newest activity first. A non-blank [query] matches titles and message text. */
    fun observeChats(query: String = ""): Flow<List<ChatSession>>

    fun observeMessages(chatId: Long): Flow<List<ChatMessage>>

    suspend fun getChat(chatId: Long): ChatSession?

    /** Creates a chat and returns its id. A blank [title] becomes the default title. */
    suspend fun createChat(title: String? = null): DataResult<Long>

    suspend fun addMessage(
        chatId: Long,
        role: ChatRole,
        content: String,
        provider: AiProviderId? = null,
        model: String? = null
    ): DataResult<Long>

    suspend fun renameChat(chatId: Long, title: String): DataResult<Unit>

    suspend fun deleteChat(chatId: Long): DataResult<Unit>

    suspend fun deleteMessage(messageId: Long): DataResult<Unit>

    suspend fun deleteAllChats(): DataResult<Unit>
}
