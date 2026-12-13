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
import com.zelnix.ai.domain.profile.ProfileManager
import com.zelnix.ai.domain.repository.ChatRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * [ChatRepository] backed by Room. It only ever sees the chats of the active profile, and it
 * waits for the profile to be known before touching the database.
 */
class RoomChatRepository(
    private val dao: ChatDao,
    private val profiles: ProfileManager,
    private val now: () -> Long = { System.currentTimeMillis() }
) : ChatRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeChats(query: String): Flow<List<ChatSession>> {
        val trimmed = query.trim()
        return profiles.current.filterNotNull().flatMapLatest { profile ->
            val source = if (trimmed.isEmpty()) {
                dao.observeChats(profile.name)
            } else {
                dao.searchChats(profile.name, LikeEscape.escape(trimmed))
            }
            source.map { rows -> rows.map { it.toDomain() } }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeMessages(chatId: Long): Flow<List<ChatMessage>> =
        profiles.current.filterNotNull().flatMapLatest { profile ->
            dao.observeMessages(chatId, profile.name)
                .map { rows -> rows.mapNotNull { it.toDomain() } }
        }

    override suspend fun getChat(chatId: Long): ChatSession? =
        try {
            dao.getChat(chatId, profiles.awaitProfile().name)?.toDomain()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SQLiteException) {
            null
        } catch (e: IllegalStateException) {
            null
        }

    override suspend fun createChat(title: String?): DataResult<Long> = safeDb {
        val profile = profiles.awaitProfile()
        val time = now()
        dao.insertChat(
            ChatEntity(
                title = ChatTitles.clean(title) ?: ChatTitles.DEFAULT,
                createdAt = time,
                updatedAt = time,
                profileId = profile.name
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
        val result = safeDb {
            dao.addMessage(
                MessageEntity(
                    chatId = chatId,
                    role = role.name,
                    content = content,
                    createdAt = now(),
                    provider = provider?.name,
                    model = model
                ),
                profiles.awaitProfile().name
            )
        }
        return when (result) {
            is DataResult.Ok ->
                result.value?.let { DataResult.Ok(it) } ?: DataResult.Failed("That chat is not available.")
            is DataResult.Failed -> result
        }
    }

    override suspend fun renameChat(chatId: Long, title: String): DataResult<Unit> {
        val clean = ChatTitles.clean(title) ?: return DataResult.Failed("The title cannot be empty.")
        return requireChanged(
            safeDb { dao.renameChat(chatId, clean, now(), profiles.awaitProfile().name) }
        )
    }

    override suspend fun deleteChat(chatId: Long): DataResult<Unit> =
        requireChanged(safeDb { dao.deleteChat(chatId, profiles.awaitProfile().name) })

    override suspend fun deleteMessage(messageId: Long): DataResult<Unit> =
        requireChanged(safeDb { dao.deleteMessage(messageId, profiles.awaitProfile().name) })

    override suspend fun deleteAllChats(): DataResult<Unit> = safeDb {
        dao.deleteAllChats(profiles.awaitProfile().name)
        Unit
    }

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
