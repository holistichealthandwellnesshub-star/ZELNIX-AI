package com.zelnix.ai.data.repository

import android.database.sqlite.SQLiteException
import com.zelnix.ai.data.local.ChatDao
import com.zelnix.ai.data.local.ChatEntity
import com.zelnix.ai.data.local.LikeEscape
import com.zelnix.ai.data.local.MessageEntity
import com.zelnix.ai.data.local.toDomain
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.chat.ChatMessage
import com.zelnix.ai.domain.model.chat.ChatRole
import com.zelnix.ai.domain.model.chat.ChatSession
import com.zelnix.ai.domain.model.chat.ChatTitles
import com.zelnix.ai.domain.repository.ChatRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** [ChatRepository] backed by Room. [now] is injectable so ordering can be tested. */
class RoomChatRepository(
    private val dao: ChatDao,
    private val now: () -> Long = { System.currentTimeMillis() }
) : ChatRepository {

    override fun observeChats(query: String): Flow<List<ChatSession>> {
        val trimmed = query.trim()
        val source = if (trimmed.isEmpty()) {
            dao.observeChats()
        } else {
            dao.searchChats(LikeEscape.escape(trimmed))
        }
        return source.map { rows -> rows.map { it.toDomain() } }
    }

    override fun observeMessages(chatId: Long): Flow<List<ChatMessage>> =
        dao.observeMessages(chatId).map { rows -> rows.mapNotNull { it.toDomain() } }

    override suspend fun getChat(chatId: Long): ChatSession? =
        try {
            dao.getChat(chatId)?.toDomain()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SQLiteException) {
            null
        } catch (e: IllegalStateException) {
            null
        }

    override suspend fun createChat(title: String?): DataResult<Long> = safeDb {
        val time = now()
        dao.insertChat(
            ChatEntity(
                title = ChatTitles.clean(title) ?: ChatTitles.DEFAULT,
                createdAt = time,
                updatedAt = time
            )
        )
    }

    override suspend fun addMessage(
        chatId: Long,
        role: ChatRole,
        content: String,
        provider: AiProviderId?,
        model: String?
    ): DataResult<Long> {
        if (content.isBlank()) return DataResult.Failed("The message is empty.")
        return safeDb {
            dao.addMessage(
                MessageEntity(
                    chatId = chatId,
                    role = role.name,
                    content = content,
                    createdAt = now(),
                    provider = provider?.name,
                    model = model
                )
            )
        }
    }

    override suspend fun renameChat(chatId: Long, title: String): DataResult<Unit> {
        val clean = ChatTitles.clean(title) ?: return DataResult.Failed("The title cannot be empty.")
        return requireChanged(safeDb { dao.renameChat(chatId, clean, now()) })
    }

    override suspend fun deleteChat(chatId: Long): DataResult<Unit> =
        requireChanged(safeDb { dao.deleteChat(chatId) })

    override suspend fun deleteMessage(messageId: Long): DataResult<Unit> =
        requireChanged(safeDb { dao.deleteMessage(messageId) })

    override suspend fun deleteAllChats(): DataResult<Unit> = safeDb { dao.deleteAllChats() }

    private fun requireChanged(result: DataResult<Int>): DataResult<Unit> = when (result) {
        is DataResult.Ok ->
            if (result.value > 0) DataResult.Ok(Unit) else DataResult.Failed("That item no longer exists.")
        is DataResult.Failed -> result
    }

    private suspend fun <T> safeDb(block: suspend () -> T): DataResult<T> = try {
        DataResult.Ok(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: SQLiteException) {
        DataResult.Failed("Could not access chat storage.")
    } catch (e: IllegalStateException) {
        DataResult.Failed("Chat storage is not available.")
    }
}
