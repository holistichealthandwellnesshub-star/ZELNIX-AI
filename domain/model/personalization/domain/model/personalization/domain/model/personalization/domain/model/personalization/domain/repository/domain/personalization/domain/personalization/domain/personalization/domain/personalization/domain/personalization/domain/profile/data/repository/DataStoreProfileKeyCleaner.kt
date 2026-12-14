package com.zelnix.ai.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.domain.profile.ProfileDataCleaner
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Deletes every setting of a profile from DataStore files. Settings of a profile are stored under a
 * key that ends with "_" and the profile name, for example "personality_GUEST".
 */
class DataStoreProfileKeyCleaner(
    private val stores: List<DataStore<Preferences>>
) : ProfileDataCleaner {

    override suspend fun purge(profile: ProfileId): DataResult<Unit> = try {
        val suffix = "_${profile.name}"
        for (store in stores) {
            store.edit { prefs ->
                val keys = prefs.asMap().keys.filter { it.name.endsWith(suffix) }
                for (key in keys) {
                    @Suppress("UNCHECKED_CAST")
                    prefs.remove(key as Preferences.Key<Any>)
                }
            }
        }
        DataResult.Ok(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        DataResult.Failed("Could not delete the saved settings.")
    }
}
