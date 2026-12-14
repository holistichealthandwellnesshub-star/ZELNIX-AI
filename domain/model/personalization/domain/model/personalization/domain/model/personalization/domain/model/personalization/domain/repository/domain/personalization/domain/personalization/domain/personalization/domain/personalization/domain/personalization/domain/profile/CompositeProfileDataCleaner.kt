package com.zelnix.ai.domain.profile

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId
import kotlin.coroutines.cancellation.CancellationException

/** Runs several cleaners. One failing never stops the others, and the first failure is reported. */
class CompositeProfileDataCleaner(private val cleaners: List<ProfileDataCleaner>) : ProfileDataCleaner {

    override suspend fun purge(profile: ProfileId): DataResult<Unit> {
        var failure: DataResult.Failed? = null
        for (cleaner in cleaners) {
            val result = try {
                cleaner.purge(profile)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DataResult.Failed("Could not delete the data.")
            }
            if (result is DataResult.Failed && failure == null) failure = result
        }
        return failure ?: DataResult.Ok(Unit)
    }
}
