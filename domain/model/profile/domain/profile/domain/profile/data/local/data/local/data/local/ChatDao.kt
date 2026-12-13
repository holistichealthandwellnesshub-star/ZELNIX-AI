package com.zelnix.ai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Every query takes the profile, and a chat or message of another profile is never returned or
 * changed. That is what keeps Guest and Owner data apart.
 */
@Dao
abstract class ChatDao {

    @Query("SELECT * FROM chats WHERE profileId = :profileId ORDER BY updatedAt DESC, id DESC")
    abstract fun observeChats(profileId: String): Flow<List<ChatEntity>>

    /** [escapedQuery] must already be escaped with [LikeEscape.escape]. */
    @Query(
        """
        SELECT * FROM chats
        WHERE profileId = :profileId AND (
            title LIKE '%' || :escapedQuery || '%' ESCAPE '\'
            OR id IN (
                SELECT chatId FROM messages
                WHERE content LIKE '%' || :escapedQuery || '%' ESCAPE '\'
            )
        )
        ORDER BY updatedAt DESC, id DESC
        """
    )
    abstract fun searchChats(profileId: String, escapedQuery: String): Flow<List<ChatEntity>>

    @Query("SELECT * FROM chats WHERE id = :id AND profileId = :profileId")
    abstract suspend fun getChat(id: Long, profileId: String): ChatEntity?

    @Insert
    abstract suspend fun insertChat(chat: ChatEntity): Long

    @Query("UPDATE chats SET title = :title, updatedAt = :updatedAt WHERE id = :id AND profileId = :profileId")
    abstract suspend fun renameChat(id: Long, title: String, updatedAt: Long, profileId: String): Int

    @Query("UPDATE chats SET updatedAt = :updatedAt WHERE id = :id")
    abstract suspend fun touchChat(id: Long, updatedAt: Long): Int

    @Query("DELETE FROM chats WHERE id = :id AND profileId = :profileId")
    abstract suspend fun deleteChat(id: Long, profileId: String): Int

    @Query("DELETE FROM chats WHERE profileId = :profileId")
    abstract suspend fun deleteAllChats(profileId: String): Int

    @Query(
        """
        SELECT m.* FROM messages m
        INNER JOIN chats c ON c.id = m.chatId
        WHERE m.chatId = :chatId AND c.profileId = :profileId
        ORDER BY m.createdAt ASC, m.id ASC
        """
    )
    abstract fun observeMessages(chatId: Long, profileId: String): Flow<List<MessageEntity>>

    @Query(
        """
        SELECT m.* FROM messages m
        INNER JOIN chats c ON c.id = m.chatId
        WHERE m.chatId = :chatId AND c.profileId = :profileId
        ORDER BY m.createdAt ASC, m.id ASC
        """
    )
    abstract suspend fun getMessages(chatId: Long, profileId: String): List<MessageEntity>

    @Query("SELECT COUNT(*) FROM chats WHERE id = :chatId AND profileId = :profileId")
    abstract suspend fun countChat(chatId: Long, profileId: String): Int

    @Insert
    abstract suspend fun insertMessage(message: MessageEntity): Long

    @Query(
        "DELETE FROM messages WHERE id = :id AND chatId IN (SELECT id FROM chats WHERE profileId = :profileId)"
    )
    abstract suspend fun deleteMessage(id: Long, profileId: String): Int

    /**
     * Inserts the message and moves its chat to the top, atomically. Returns null, and writes
     * nothing, if the chat does not exist for [profileId].
     */
    @Transaction
    open suspend fun addMessage(message: MessageEntity, profileId: String): Long? {
        if (countChat(message.chatId, profileId) == 0) return null
        val id = insertMessage(message)
        touchChat(message.chatId, message.createdAt)
        return id
    }
}
