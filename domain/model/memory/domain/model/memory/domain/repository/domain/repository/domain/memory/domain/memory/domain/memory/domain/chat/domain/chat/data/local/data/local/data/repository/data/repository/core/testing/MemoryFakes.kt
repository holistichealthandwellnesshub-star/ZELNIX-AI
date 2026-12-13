package com.zelnix.ai.testing

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.memory.MemoryCategory
import com.zelnix.ai.domain.model.memory.MemoryItem
import com.zelnix.ai.domain.repository.MemoryRepository
import com.zelnix.ai.domain.repository.MemorySettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeMemoryRepository : MemoryRepository {
    private val state = MutableStateFlow<List<MemoryItem>>(emptyList())
    private var nextId = 1L
    private var clock = 0L

    var failWrites = false

    /** Every add call, including ones that failed. */
    val adds = mutableListOf<Triple<MemoryCategory, String, Long?>>()

    val items: List<MemoryItem> get() = state.value

    override fun observe(query: String): Flow<List<MemoryItem>> = state.map { list ->
        if (query.isBlank()) list else list.filter { it.content.contains(query.trim(), ignoreCase = true) }
    }

    override suspend fun add(category: MemoryCategory, content: String, chatId: Long?): DataResult<Long> {
        adds.add(Triple(category, content, chatId))
        if (failWrites) return DataResult.Failed("storage down")
        val id = nextId++
        val time = ++clock
        state.value = listOf(MemoryItem(id, category, content, chatId, time, time)) + state.value
        return DataResult.Ok(id)
    }

    override suspend fun update(id: Long, category: MemoryCategory, content: String): DataResult<Unit> {
        if (failWrites) return DataResult.Failed("storage down")
        if (state.value.none { it.id == id }) return DataResult.Failed("That note no longer exists.")
        val time = ++clock
        state.value = state.value.map {
            if (it.id == id) it.copy(category = category, content = content, updatedAt = time) else it
        }
        return DataResult.Ok(Unit)
    }

    override suspend fun delete(id: Long): DataResult<Unit> {
        if (state.value.none { it.id == id }) return DataResult.Failed("That note no longer exists.")
        state.value = state.value.filter { it.id != id }
        return DataResult.Ok(Unit)
    }

    override suspend fun deleteAll(): DataResult<Unit> {
        state.value = emptyList()
        return DataResult.Ok(Unit)
    }

    override suspend fun forPrompt(chatId: Long): List<MemoryItem> =
        state.value.filter { it.chatId == null || it.chatId == chatId }
}

class FakeMemorySettingsRepository(initial: Boolean = true) : MemorySettingsRepository {
    private val state = MutableStateFlow(initial)
    override val enabled: Flow<Boolean> = state

    override suspend fun setEnabled(enabled: Boolean): DataResult<Unit> {
        state.value = enabled
        return DataResult.Ok(Unit)
    }
}
