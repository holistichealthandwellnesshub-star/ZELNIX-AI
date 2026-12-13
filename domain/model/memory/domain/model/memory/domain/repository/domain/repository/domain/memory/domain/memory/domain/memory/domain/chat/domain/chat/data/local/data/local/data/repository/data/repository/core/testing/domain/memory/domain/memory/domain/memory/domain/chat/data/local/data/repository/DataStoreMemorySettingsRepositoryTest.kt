package com.zelnix.ai.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.profile.ProfileManager
import com.zelnix.ai.testing.FakeActiveProfileStore
import com.zelnix.ai.testing.FakeProfileDataCleaner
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

class DataStoreMemorySettingsRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var profiles: ProfileManager
    private lateinit var repo: DataStoreMemorySettingsRepository

    @Before
    fun setUp() {
        dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(tmp.root, "memory.preferences_pb") }
        )
        profiles = ProfileManager(
            FakeActiveProfileStore(),
            FakeProfileDataCleaner(),
            CoroutineScope(Dispatchers.Unconfined)
        )
        repo = DataStoreMemorySettingsRepository(dataStore, profiles)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun memoryIsOnByDefault() = runBlocking<Unit> {
        assertTrue(repo.enabled.first())
    }

    @Test
    fun theChoiceIsSavedAndSurvivesANewInstance() = runBlocking<Unit> {
        assertTrue(repo.setEnabled(false) is DataResult.Ok)
        assertEquals(false, repo.enabled.first())

        val reopened = DataStoreMemorySettingsRepository(dataStore, profiles)
        assertEquals(false, reopened.enabled.first())
    }

    @Test
    fun theSwitchBelongsToTheActiveProfile() = runBlocking<Unit> {
        repo.setEnabled(false)
        assertEquals(false, repo.enabled.first())

        profiles.enterGuest()
        assertEquals(true, repo.enabled.first())

        repo.setEnabled(false)
        profiles.exitGuest()
        assertEquals(false, repo.enabled.first())

        repo.setEnabled(true)
        profiles.enterGuest()
        assertEquals(false, repo.enabled.first())
    }
}
