package com.zelnix.ai.domain.memory

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.memory.MemoryCategory
import com.zelnix.ai.domain.model.memory.MemoryItem
import com.zelnix.ai.domain.repository.MemoryRepository
import com.zelnix.ai.domain.repository.MemorySettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * The one entry point for memory. It applies the on/off switch and the content rules, so
 * screens and the chat engine cannot skip them.
 */
class MemoryManager(
    private val repository: MemoryRepository,
    private val settings: MemorySettingsRepository
) {
    val enabled: Flow<Boolean> get() = settings.enabled

    fun observe(query: String = ""): Flow<List<MemoryItem>> = repository.observe(query)

    /** Saves a note. A non-null [chatId] makes it a session note for that chat. Blocked while memory is off. */
    suspend fun add(category: MemoryCategory, raw: String, chatId: Long? = null): DataResult<Long> {
        if (!settings.enabled.first()) return DataResult.Failed(OFF_MESSAGE)
        val content = when (val prepared = MemoryRules.prepare(raw)) {
            is DataResult.Ok -> prepared.value
            is DataResult.Failed -> return prepared
        }
        return repository.add(category, content, chatId)
    }

    /** Editing and deleting stay possible while memory is off, so notes can always be managed. */
    suspend fun update(id: Long, category: MemoryCategory, raw: String): DataResult<Unit> {
        val content = when (val prepared = MemoryRules.prepare(raw)) {
            is DataResult.Ok -> prepared.value
            is DataResult.Failed -> return prepared
        }
        return repository.update(id, category, content)
    }

    suspend fun delete(id: Long): DataResult<Unit> = repository.delete(id)

    suspend fun deleteAll(): DataResult<Unit> = repository.deleteAll()

    suspend fun setEnabled(enabled: Boolean): DataResult<Unit> = settings.setEnabled(enabled)

    /** The notes block for [chatId], or null when memory is off or there is nothing to send. */
    suspend fun promptBlock(chatId: Long): String? {
        if (!settings.enabled.first()) return null
        return MemoryPrompt.build(repository.forPrompt(chatId))
    }

    companion object {
        const val OFF_MESSAGE = "Memory is turned off. Turn it on to save notes."
    }
}
