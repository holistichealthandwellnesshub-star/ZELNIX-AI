package com.zelnix.ai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ChatDao {

    @Query("SELECT * FROM chats ORDER BY updatedAt DESC, id DESC")
    abstract fun observeChats(): Flow<List<ChatEntity>>

    /** [escapedQuery] must already be escaped with [LikeEscape.escape]. */
    @Query(
        """
        SELECT * FROM chats
        WHERE title LIKE '%' || :escapedQuery || '%' ESCAPE '\'
           OR id IN (
                SELECT chatId FROM messages
                WHERE content LIKE '%' || :escapedQuery || '%' ESCAPE '\'
           )
        ORDER BY updatedAt DESC, id DESC
        """
    )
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

    /** Inserts the message and moves its chat to the top of the list, atomically. */
    @Transaction
    open suspend fun addMessage(message: MessageEntity): Long {
        val id = insertMessage(message)
        touchChat(message.chatId, message.createdAt)
        return id
    }
}
