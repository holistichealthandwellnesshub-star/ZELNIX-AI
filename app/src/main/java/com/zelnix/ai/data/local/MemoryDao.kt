package com.zelnix.ai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories WHERE profileId = :profileId ORDER BY updatedAt DESC, id DESC")
    fun observeAll(profileId: String): Flow<List<MemoryEntity>>

    /** escapedQuery must already be escaped with LikeEscape.escape. */
    @Query("""
        SELECT * FROM memories
        WHERE profileId = :profileId AND content LIKE '%' || :escapedQuery || '%' ESCAPE '\\'
        ORDER BY updatedAt DESC, id DESC
    """)
    fun search(profileId: String, escapedQuery: String): Flow<List<MemoryEntity>>

    @Query("""
        SELECT * FROM memories
        WHERE profileId = :profileId AND (chatId IS NULL OR chatId = :chatId)
        ORDER BY updatedAt DESC, id DESC
    """)
    suspend fun forPrompt(profileId: String, chatId: Long): List<MemoryEntity>

    @Query("SELECT COUNT(*) FROM memories WHERE profileId = :profileId")
    suspend fun count(profileId: String): Int

    @Query("""
        SELECT COUNT(*) FROM memories
        WHERE profileId = :profileId
          AND content = :content COLLATE NOCASE
          AND ((:chatId IS NULL AND chatId IS NULL) OR chatId = :chatId)
    """)
    suspend fun countSame(profileId: String, content: String, chatId: Long?): Int

    @Insert
    suspend fun insert(memory: MemoryEntity): Long

    @Query("UPDATE memories SET content = :content, category = :category, updatedAt = :updatedAt WHERE id = :id AND profileId = :profileId")
    suspend fun update(id: Long, profileId: String, content: String, category: String, updatedAt: Long): Int

    @Query("DELETE FROM memories WHERE id = :id AND profileId = :profileId")
    suspend fun delete(id: Long, profileId: String): Int

    @Query("DELETE FROM memories WHERE profileId = :profileId")
    suspend fun deleteAll(profileId: String): Int
}
