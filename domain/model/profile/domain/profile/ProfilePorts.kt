package com.zelnix.ai.domain.profile

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId

/** Remembers which profile is active, so a restart cannot hand Owner data to a guest. */
interface ActiveProfileStore {
    /**
     * The saved profile. A fresh install is OWNER. A value that cannot be read or understood is
     * GUEST, because showing less data is the safe mistake.
     */
    suspend fun read(): ProfileId

    suspend fun write(profile: ProfileId): DataResult<Unit>
}

/** Deletes everything a profile owns: chats, their messages and memories. */
interface ProfileDataCleaner {
    suspend fun purge(profile: ProfileId): DataResult<Unit>
}
