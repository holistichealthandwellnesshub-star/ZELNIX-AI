package com.zelnix.ai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ChatDao {

    // Legacy unscoped methods remain for migration-era tests and internal maintenance only.
    @Query("SELECT * FROM chats ORDER BY updatedAt DESC, id DESC")
    abstract fun observeChats(): Flow<List<ChatEntity>>

    /** escapedQuery must already be escaped with LikeEscape.escape. */
    @Query("""
        SELECT * FROM chats
        WHERE title LIKE '%' || :escapedQuery || '%' ESCAPE '\\'
           OR id IN (
                SELECT chatId FROM messages
                WHERE content LIKE '%' || :escapedQuery || '%' ESCAPE '\\'
           )
        ORDER BY updatedAt DESC, id DESC
    """)
    abstract fun searchChats(escapedQuery: String): Flow<List<ChatEntity>>

    @Query("SELECT * FROM chats WHERE id = :id")
    abstract suspend fun getChat(id: Long): ChatEntity?

    @Insert
    abstract suspend fun insertChat(chat: ChatEntity): Long

    @Query("UPDATE chats SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    abstract suspend fun renameChat(id: Long, title: String, updatedAt: Long): Int

    @Query("UPDATE chats SET updatedAt = :updatedAt WHERE id = :id")
    abstract suspend fun touchChat(id: Long, updatedAt: Long): Int

    @Query("DELETE FROM chats WHERE id = :id")
    abstract suspend fun deleteChat(id: Long): Int

    @Query("DELETE FROM chats")
    abstract suspend fun deleteAllChats()

    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY createdAt ASC, id ASC")
    abstract fun observeMessages(chatId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY createdAt ASC, id ASC")
    abstract suspend fun getMessages(chatId: Long): List<MessageEntity>

    @Insert
    abstract suspend fun insertMessage(message: MessageEntity): Long

    @Query("DELETE FROM messages WHERE id = :id")
    abstract suspend fun deleteMessage(id: Long): Int

    /** Inserts a message and updates chat activity atomically. */
    @Transaction
    open suspend fun addMessage(message: MessageEntity): Long {
        val id = insertMessage(message)
        touchChat(message.chatId, message.createdAt)
        return id
    }

    // Profile-scoped methods used by the app. These prevent one profile from reading or changing
    // another profile's chats or messages, even if it knows their database IDs.
    @Query("SELECT * FROM chats WHERE profileId = :profileId ORDER BY updatedAt DESC, id DESC")
    abstract fun observeChatsForProfile(profileId: String): Flow<List<ChatEntity>>

    @Query("""
        SELECT * FROM chats
        WHERE profileId = :profileId AND (
            title LIKE '%' || :escapedQuery || '%' ESCAPE '\\'
            OR id IN (
                SELECT chatId FROM messages
                WHERE content LIKE '%' || :escapedQuery || '%' ESCAPE '\\'
            )
        )
        ORDER BY updatedAt DESC, id DESC
    """)
    abstract fun searchChatsForProfile(profileId: String, escapedQuery: String): Flow<List<ChatEntity>>

    @Query("SELECT * FROM chats WHERE id = :id AND profileId = :profileId")
    abstract suspend fun getChatForProfile(id: Long, profileId: String): ChatEntity?

    @Query("UPDATE chats SET title = :title, updatedAt = :updatedAt WHERE id = :id AND profileId = :profileId")
    abstract suspend fun renameChatForProfile(id: Long, title: String, updatedAt: Long, profileId: String): Int

    @Query("DELETE FROM chats WHERE id = :id AND profileId = :profileId")
    abstract suspend fun deleteChatForProfile(id: Long, profileId: String): Int

    @Query("DELETE FROM chats WHERE profileId = :profileId")
    abstract suspend fun deleteAllChatsForProfile(profileId: String): Int

    @Query("""
        SELECT m.* FROM messages m
        INNER JOIN chats c ON c.id = m.chatId
        WHERE m.chatId = :chatId AND c.profileId = :profileId
        ORDER BY m.createdAt ASC, m.id ASC
    """)
    abstract fun observeMessagesForProfile(chatId: Long, profileId: String): Flow<List<MessageEntity>>

    @Query("SELECT COUNT(*) FROM chats WHERE id = :chatId AND profileId = :profileId")
    abstract suspend fun countChatForProfile(chatId: Long, profileId: String): Int

    @Query("""
        DELETE FROM messages
        WHERE id = :id AND chatId IN (SELECT id FROM chats WHERE profileId = :profileId)
    """)
    abstract suspend fun deleteMessageForProfile(id: Long, profileId: String): Int

    /** Refuses to write if chatId does not belong to profileId. */
    @Transaction
    open suspend fun addMessageForProfile(message: MessageEntity, profileId: String): Long? {
        if (countChatForProfile(message.chatId, profileId) == 0) return null
        val id = insertMessage(message)
        touchChat(message.chatId, message.createdAt)
        return id
    }
}
