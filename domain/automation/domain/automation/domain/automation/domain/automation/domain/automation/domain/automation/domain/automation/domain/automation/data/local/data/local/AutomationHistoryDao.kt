package com.zelnix.ai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Every query takes the profile, so one profile can never read or delete another's history. */
@Dao
abstract class AutomationHistoryDao {

    @Query("SELECT * FROM automation_history WHERE profileId = :profileId ORDER BY createdAt DESC, id DESC")
    abstract fun observe(profileId: String): Flow<List<AutomationHistoryEntity>>

    @Insert
    abstract suspend fun insert(entity: AutomationHistoryEntity): Long

    /** Keeps only the newest [keep] entries of the profile. */
    @Query(
        """
        DELETE FROM automation_history
        WHERE profileId = :profileId AND id NOT IN (
            SELECT id FROM automation_history
            WHERE profileId = :profileId
            ORDER BY createdAt DESC, id DESC
            LIMIT :keep
        )
        """
    )
    abstract suspend fun prune(profileId: String, keep: Int): Int

    @Query("DELETE FROM automation_history WHERE profileId = :profileId")
    abstract suspend fun deleteAll(profileId: String): Int

    @Query("SELECT COUNT(*) FROM automation_history WHERE profileId = :profileId")
    abstract suspend fun count(profileId: String): Int

    @Transaction
    open suspend fun insertAndPrune(entity: AutomationHistoryEntity, keep: Int): Long {
        val id = insert(entity)
        prune(entity.profileId, keep)
        return id
    }
}
