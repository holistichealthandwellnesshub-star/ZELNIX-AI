package com.zelnix.ai.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreProfileKeyCleanerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var first: DataStore<Preferences>
    private lateinit var second: DataStore<Preferences>

    @Before
    fun setUp() {
        first = PreferenceDataStoreFactory.create(scope = scope) { File(tmp.root, "first.preferences_pb") }
        second = PreferenceDataStoreFactory.create(scope = scope) { File(tmp.root, "second.preferences_pb") }
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    private suspend fun names(store: DataStore<Preferences>): Set<String> =
        store.data.first().asMap().keys.map { it.name }.toSet()

    @Test
    fun onlyKeysOfTheGivenProfileAreRemovedFromEveryStore() = runBlocking<Unit> {
        first.edit {
            it[stringPreferencesKey("personality_OWNER")] = "FUNNY"
            it[stringPreferencesKey("personality_GUEST")] = "SERIOUS"
            it[stringPreferencesKey("unrelated")] = "keep"
        }
        second.edit {
            it[booleanPreferencesKey("memory_enabled_OWNER")] = false
            it[booleanPreferencesKey("memory_enabled_GUEST")] = false
        }

        val result = DataStoreProfileKeyCleaner(listOf(first, second)).purge(ProfileId.GUEST)

        assertTrue(result is DataResult.Ok)
        assertEquals(setOf("personality_OWNER", "unrelated"), names(first))
        assertEquals(setOf("memory_enabled_OWNER"), names(second))
    }

    @Test
    fun purgingWhenNothingMatchesIsAHarmlessSuccess() = runBlocking<Unit> {
        first.edit { it[stringPreferencesKey("personality_OWNER")] = "FUNNY" }

        assertTrue(DataStoreProfileKeyCleaner(listOf(first)).purge(ProfileId.GUEST) is DataResult.Ok)

        assertEquals(setOf("personality_OWNER"), names(first))
    }

    @Test
    fun aKeyNamedLikeTheProfileInTheMiddleIsKept() = runBlocking<Unit> {
        first.edit { it[stringPreferencesKey("GUEST_note")] = "keep" }

        DataStoreProfileKeyCleaner(listOf(first)).purge(ProfileId.GUEST)

        assertEquals(setOf("GUEST_note"), names(first))
    }
}
