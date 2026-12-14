package com.zelnix.ai.data.repository

import android.database.sqlite.SQLiteException
import com.zelnix.ai.data.local.ChatDao
import com.zelnix.ai.data.local.LikeEscape
import com.zelnix.ai.data.local.MemoryDao
import com.zelnix.ai.data.local.MemoryEntity
import com.zelnix.ai.data.local.toDomain
import com.zelnix.ai.domain.memory.MemoryRules
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.memory.MemoryCategory
import com.zelnix.ai.domain.model.memory.MemoryItem
import com.zelnix.ai.domain.profile.ProfileManager
import com.zelnix.ai.domain.repository.MemoryRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * [MemoryRepository] backed by Room. It only ever sees notes of the active profile, and it waits
 * for the profile to be known before touching the database.
 */
class RoomMemoryRepository(
    private val dao: MemoryDao,
    private val chatDao: ChatDao,
    private val profiles: ProfileManager,
    private val now: () -> Long = { System.currentTimeMillis() }
) : MemoryRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(query: String): Flow<List<MemoryItem>> {
        val trimmed = query.trim()
        return profiles.current.filterNotNull().flatMapLatest { profile ->
            val source = if (trimmed.isEmpty()) {
                dao.observeAll(profile.name)
            } else {
                dao.search(profile.name, LikeEscape.escape(trimmed))
            }
            source.map { rows -> rows.mapNotNull { it.toDomain() } }
        }
    }

    override suspend fun add(
        category: MemoryCategory,
        content: String,
        chatId: Long?
    ): DataResult<Long> = guarded<Long> {
        val profile = profiles.awaitProfile().name
        if (chatId != null && chatDao.getChatForProfile(chatId, profile) == null) {
            return@guarded DataResult.Failed("That chat is not available.")
        }
        if (dao.count(profile) >= MemoryRules.MAX_COUNT) {
            return@guarded DataResult.Failed(
                "You have reached the limit of ${MemoryRules.MAX_COUNT} notes. Delete some to add more."
            )
        }
        if (dao.countSame(profile, content, chatId) > 0) {
            return@guarded DataResult.Failed("You already saved that.")
        }
        val time = now()
        DataResult.Ok(
            dao.insert(
                MemoryEntity(
                    profileId = profile,
                    category = category.name,
                    content = content,
                    chatId = chatId,
                    createdAt = time,
                    updatedAt = time
                )
            )
        )
    }

    override suspend fun update(
        id: Long,
        category: MemoryCategory,
        content: String
    ): DataResult<Unit> = requireChanged(
        guarded<Int> {
            DataResult.Ok(dao.update(id, profiles.awaitProfile().name, content, category.name, now()))
        }
    )

    override suspend fun delete(id: Long): DataResult<Unit> = requireChanged(
        guarded<Int> { DataResult.Ok(dao.delete(id, profiles.awaitProfile().name)) }
    )

    override suspend fun deleteAll(): DataResult<Unit> = guarded<Unit> {
        dao.deleteAll(profiles.awaitProfile().name)
        DataResult.Ok(Unit)
    }

    override suspend fun forPrompt(chatId: Long): List<MemoryItem> = try {
        dao.forPrompt(profiles.awaitProfile().name, chatId).mapNotNull { it.toDomain() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: SQLiteException) {
        emptyList()
    } catch (e: IllegalStateException) {
        emptyList()
    }

    private fun requireChanged(result: DataResult<Int>): DataResult<Unit> = when (result) {
        is DataResult.Ok ->
            if (result.value > 0) DataResult.Ok(Unit) else DataResult.Failed("That note no longer exists.")
        is DataResult.Failed -> result
    }

    private suspend fun <T> guarded(block: suspend () -> DataResult<T>): DataResult<T> = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: SQLiteException) {
        DataResult.Failed("Could not access memory storage.")
    } catch (e: IllegalStateException) {
        DataResult.Failed("Memory storage is not available.")
    }
}
