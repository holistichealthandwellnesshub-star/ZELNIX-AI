package com.zelnix.ai.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.domain.profile.ActiveProfileStore
import java.io.File
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first

/**
 * Saves the active profile. Anything unreadable or unrecognised reads as GUEST, not OWNER, so a
 * damaged file can never expose Owner data.
 */
class DataStoreActiveProfileStore(
    private val dataStore: DataStore<Preferences>
) : ActiveProfileStore {

    override suspend fun read(): ProfileId = try {
        val stored = dataStore.data.first()[KEY]
        if (stored == null) ProfileId.OWNER else ProfileId.fromName(stored) ?: ProfileId.GUEST
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        ProfileId.GUEST
    }

    override suspend fun write(profile: ProfileId): DataResult<Unit> = try {
        dataStore.edit { it[KEY] = profile.name }
        DataResult.Ok(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        DataResult.Failed("Could not save the profile.")
    }

    companion object {
        val KEY = stringPreferencesKey("active_profile")

        /** A corrupt file is replaced by one that says GUEST, so the Owner has to confirm to get back in. */
        fun createDataStore(scope: CoroutineScope, produceFile: () -> File): DataStore<Preferences> =
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { preferencesOf(KEY to ProfileId.GUEST.name) },
                scope = scope,
                produceFile = produceFile
            )
    }
}
