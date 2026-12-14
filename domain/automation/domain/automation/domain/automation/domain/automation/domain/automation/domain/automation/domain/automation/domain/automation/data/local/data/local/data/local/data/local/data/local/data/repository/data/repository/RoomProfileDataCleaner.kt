package com.zelnix.ai.data.repository

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import com.zelnix.ai.data.local.ZelnixDatabase
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.domain.profile.ProfileDataCleaner
import kotlin.coroutines.cancellation.CancellationException

/** Deletes a profile's chats (their messages and session memories go with them), memories and automation history, in one transaction. */
class RoomProfileDataCleaner(private val database: ZelnixDatabase) : ProfileDataCleaner {

    override suspend fun purge(profile: ProfileId): DataResult<Unit> = try {
        database.withTransaction {
            database.chatDao().deleteAllChats(profile.name)
            database.memoryDao().deleteAll(profile.name)
            database.automationHistoryDao().deleteAll(profile.name)
        }
        DataResult.Ok(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: SQLiteException) {
        DataResult.Failed("Could not delete the data.")
    } catch (e: IllegalStateException) {
        DataResult.Failed("Storage is not available.")
    }
}
