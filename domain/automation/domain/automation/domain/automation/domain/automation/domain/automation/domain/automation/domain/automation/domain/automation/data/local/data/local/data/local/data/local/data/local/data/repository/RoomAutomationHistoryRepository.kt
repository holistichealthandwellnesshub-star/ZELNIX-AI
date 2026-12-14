package com.zelnix.ai.data.repository

import android.database.sqlite.SQLiteException
import com.zelnix.ai.data.local.AutomationHistoryDao
import com.zelnix.ai.data.local.AutomationHistoryEntity
import com.zelnix.ai.data.local.toDomain
import com.zelnix.ai.domain.automation.AutomationHistoryRepository
import com.zelnix.ai.domain.automation.AutomationOutcome
import com.zelnix.ai.domain.automation.AutomationRecord
import com.zelnix.ai.domain.automation.AutomationRecordRules
import com.zelnix.ai.domain.memory.MemoryRules
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.profile.ProfileManager
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/** History in Room. It only ever sees the active profile's entries and keeps the newest 200. */
class RoomAutomationHistoryRepository(
    private val dao: AutomationHistoryDao,
    private val profiles: ProfileManager,
    private val now: () -> Long = { System.currentTimeMillis() }
) : AutomationHistoryRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(): Flow<List<AutomationRecord>> =
        profiles.current.filterNotNull().flatMapLatest { profile ->
            dao.observe(profile.name).map { rows -> rows.mapNotNull { it.toDomain() } }
        }

    override suspend fun add(
        actionId: String,
        title: String,
        outcome: AutomationOutcome,
        message: String
    ): DataResult<Unit> = guarded {
        dao.insertAndPrune(
            AutomationHistoryEntity(
                profileId = profiles.awaitProfile().name,
                actionId = actionId,
                title = MemoryRules.flatten(title).take(AutomationRecordRules.MAX_TITLE),
                outcome = outcome.name,
                message = AutomationRecordRules.clip(message),
                createdAt = now()
            ),
            AutomationRecordRules.MAX_KEPT
        )
    }

    override suspend fun clear(): DataResult<Unit> = guarded {
        dao.deleteAll(profiles.awaitProfile().name)
    }

    private suspend fun guarded(block: suspend () -> Any): DataResult<Unit> = try {
        block()
        DataResult.Ok(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: SQLiteException) {
        DataResult.Failed("Could not access the history.")
    } catch (e: IllegalStateException) {
        DataResult.Failed("History storage is not available.")
    }
}
