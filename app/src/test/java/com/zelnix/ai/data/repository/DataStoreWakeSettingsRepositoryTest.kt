package com.zelnix.ai.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.voice.WakePhrases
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

class DataStoreWakeSettingsRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repo: DataStoreWakeSettingsRepository

    @Before
    fun setUp() {
        dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(tmp.root, "wake.preferences_pb") }
        )
        repo = DataStoreWakeSettingsRepository(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun startsWithOnlyTheBuiltInPhrases() = runBlocking {
        val s = repo.settings.first()
        assertTrue(s.customPhrases.isEmpty())
        assertEquals(WakePhrases.DEFAULTS, s.activePhrases)
    }

    @Test
    fun addedPhrasesAreNormalizedAndBecomeActive() = runBlocking {
        assertTrue(repo.addPhrase("  Hello, Computer! ") is DataResult.Ok)
        val s = repo.settings.first()
        assertEquals(listOf("hello computer"), s.customPhrases)
        assertTrue("hello computer" in s.activePhrases)
    }

    @Test
    fun invalidDuplicateAndBuiltInPhrasesAreRejected() = runBlocking {
        assertTrue(repo.addPhrase("ab") is DataResult.Failed)
        assertTrue(repo.addPhrase("Hey ZELNIX") is DataResult.Failed)
        repo.addPhrase("hello computer")
        assertTrue(repo.addPhrase("Hello Computer!") is DataResult.Failed)
        assertEquals(1, repo.settings.first().customPhrases.size)
    }

    @Test
    fun theNumberOfCustomPhrasesIsLimited() = runBlocking {
        repeat(WakePhrases.MAX_CUSTOM) { assertTrue(repo.addPhrase("phrase number ${'a' + it}") is DataResult.Ok) }
        assertTrue(repo.addPhrase("one more phrase") is DataResult.Failed)
        assertEquals(WakePhrases.MAX_CUSTOM, repo.settings.first().customPhrases.size)
    }

    @Test
    fun removingAPhrase() = runBlocking {
        repo.addPhrase("hello computer")
        assertTrue(repo.removePhrase("Hello Computer") is DataResult.Ok)
        assertTrue(repo.settings.first().customPhrases.isEmpty())
        assertTrue(repo.removePhrase("hello computer") is DataResult.Failed)
    }

    @Test
    fun builtInPhrasesCannotBeRemoved() = runBlocking {
        assertTrue(repo.removePhrase("hey zelnix") is DataResult.Failed)
        assertTrue("hey zelnix" in repo.settings.first().activePhrases)
    }

    @Test
    fun corruptStoredDataIsCleanedWhenRead() = runBlocking {
        dataStore.edit {
            it[stringPreferencesKey("wake_custom_phrases")] = "ok phrase\n!!\nhey zelnix\nok phrase\nx"
        }
        assertEquals(listOf("ok phrase"), repo.settings.first().customPhrases)
    }
}
