package com.zelnix.ai.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.domain.profile.ProfileManager
import com.zelnix.ai.domain.repository.MemorySettingsRepository
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/** One on/off switch per profile, stored in DataStore. Nothing secret is stored here. */
class DataStoreMemorySettingsRepository(
    private val dataStore: DataStore<Preferences>,
    private val profiles: ProfileManager
) : MemorySettingsRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override val enabled: Flow<Boolean> = profiles.current.filterNotNull().flatMapLatest { profile ->
        dataStore.data
            .catch { error ->
                if (error is IOException) emit(emptyPreferences()) else throw error
            }
            .map { it[key(profile)] ?: true }
    }.distinctUntilChanged()

    override suspend fun setEnabled(enabled: Boolean): DataResult<Unit> = try {
        val profile = profiles.awaitProfile()
        dataStore.edit { it[key(profile)] = enabled }
        DataResult.Ok(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        DataResult.Failed("Could not save the memory setting.")
    }

    private fun key(profile: ProfileId) = booleanPreferencesKey("memory_enabled_${profile.name}")
}
