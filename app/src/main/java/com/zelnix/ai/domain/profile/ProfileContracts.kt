package com.zelnix.ai.domain.profile

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId

/** Persists which local profile is active. */
interface ActiveProfileStore {
    suspend fun read(): ProfileId
    suspend fun write(profile: ProfileId): DataResult<Unit>
}

/** Deletes all data owned by the requested profile. */
interface ProfileDataCleaner {
    suspend fun purge(profile: ProfileId): DataResult<Unit>
}
