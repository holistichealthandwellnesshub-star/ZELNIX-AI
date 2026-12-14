package com.zelnix.ai.domain.repository

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.memory.MemoryCategory
import com.zelnix.ai.domain.model.memory.MemoryItem
import kotlinx.coroutines.flow.Flow

/** Notes of the active profile. Callers pass content that has already been cleaned and checked. */
interface MemoryRepository {

    /** Newest first. A non-blank [query] matches note text literally. */
    fun observe(query: String = ""): Flow<List<MemoryItem>>

    /** Fails if the note is a duplicate, the limit is reached, or [chatId] is not a chat of this profile. */
    suspend fun add(category: MemoryCategory, content: String, chatId: Long?): DataResult<Long>

    suspend fun update(id: Long, category: MemoryCategory, content: String): DataResult<Unit>

    suspend fun delete(id: Long): DataResult<Unit>

    suspend fun deleteAll(): DataResult<Unit>

    /** General notes plus the session notes of [chatId]. Empty if storage cannot be read. */
    suspend fun forPrompt(chatId: Long): List<MemoryItem>
}
