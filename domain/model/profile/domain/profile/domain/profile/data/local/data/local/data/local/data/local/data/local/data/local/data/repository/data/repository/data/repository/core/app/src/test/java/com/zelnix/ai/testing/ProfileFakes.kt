package com.zelnix.ai.testing

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.domain.profile.ActiveProfileStore
import com.zelnix.ai.domain.profile.ProfileDataCleaner
import kotlinx.coroutines.CompletableDeferred

/** Records "write:X" in [events] so tests can check the order of steps. */
class FakeActiveProfileStore(
    var saved: ProfileId = ProfileId.OWNER,
    private val events: MutableList<String> = mutableListOf()
) : ActiveProfileStore {
    val writes = mutableListOf<ProfileId>()
    var failWrites = false
    var readError: Exception? = null
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun read(): ProfileId {
        gate?.await()
        readError?.let { throw it }
        return saved
    }

    override suspend fun write(profile: ProfileId): DataResult<Unit> {
        if (failWrites) return DataResult.Failed("disk full")
        events.add("write:${profile.name}")
        writes.add(profile)
        saved = profile
        return DataResult.Ok(Unit)
    }
}

/** Records "purge:X" in [events]. */
class FakeProfileDataCleaner(
    private val events: MutableList<String> = mutableListOf()
) : ProfileDataCleaner {
    val purged = mutableListOf<ProfileId>()
    var fail = false

    override suspend fun purge(profile: ProfileId): DataResult<Unit> {
        events.add("purge:${profile.name}")
        purged.add(profile)
        return if (fail) DataResult.Failed("busy") else DataResult.Ok(Unit)
    }
}
