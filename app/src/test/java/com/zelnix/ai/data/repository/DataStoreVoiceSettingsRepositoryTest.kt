package com.zelnix.ai.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.voice.VoiceLanguage
import com.zelnix.ai.domain.voice.VoiceProviderId
import com.zelnix.ai.domain.voice.VoiceSettings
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

class DataStoreVoiceSettingsRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repo: DataStoreVoiceSettingsRepository

    @Before
    fun setUp() {
        dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(tmp.root, "voice.preferences_pb") }
        )
        repo = DataStoreVoiceSettingsRepository(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun defaultsWhenNothingIsStored() = runBlocking {
        assertEquals(VoiceSettings(), repo.settings.first())
    }

    @Test
    fun languageAndProviderPersist() = runBlocking {
        assertTrue(repo.setLanguage(VoiceLanguage.HINDI) is DataResult.Ok)
        assertTrue(repo.setProvider(VoiceProviderId.ELEVENLABS) is DataResult.Ok)
        val s = repo.settings.first()
        assertEquals(VoiceLanguage.HINDI, s.language)
        assertEquals(VoiceProviderId.ELEVENLABS, s.provider)
    }

    @Test
    fun validSpeedPersistsAndInvalidSpeedIsRejected() = runBlocking {
        assertTrue(repo.setSpeechRate(1.5f) is DataResult.Ok)
        assertTrue(repo.setSpeechRate(0.1f) is DataResult.Failed)
        assertTrue(repo.setSpeechRate(3.0f) is DataResult.Failed)
        assertTrue(repo.setSpeechRate(Float.NaN) is DataResult.Failed)
        assertEquals(1.5f, repo.settings.first().speechRate, 0.0001f)
    }

    @Test
    fun voiceIdIsTrimmedValidatedAndClearable() = runBlocking {
        assertTrue(repo.setCloudVoiceId("  abc123  ") is DataResult.Ok)
        assertEquals("abc123", repo.settings.first().cloudVoiceId)

        assertTrue(repo.setCloudVoiceId("../x") is DataResult.Failed)
        assertEquals("abc123", repo.settings.first().cloudVoiceId)

        assertTrue(repo.setCloudVoiceId("   ") is DataResult.Ok)
        assertEquals("", repo.settings.first().cloudVoiceId)
    }

    @Test
    fun cloudModelValidationAndReset() = runBlocking {
        assertTrue(repo.setCloudModel("my-model") is DataResult.Ok)
        assertEquals("my-model", repo.settings.first().cloudModel)

        assertTrue(repo.setCloudModel("has space") is DataResult.Failed)
        assertEquals("my-model", repo.settings.first().cloudModel)

        assertTrue(repo.setCloudModel("") is DataResult.Ok)
        assertEquals(VoiceSettings.DEFAULT_CLOUD_MODEL, repo.settings.first().cloudModel)
    }

    @Test
    fun corruptStoredValuesFallBackToSafeOnes() = runBlocking {
        dataStore.edit {
            it[stringPreferencesKey("voice_language")] = "NOT_A_LANGUAGE"
            it[stringPreferencesKey("voice_provider")] = "NOT_A_PROVIDER"
            it[stringPreferencesKey("cloud_voice_id")] = "../bad"
            it[floatPreferencesKey("speech_rate")] = 9f
        }
        val s = repo.settings.first()
        assertEquals(VoiceLanguage.SYSTEM, s.language)
        assertEquals(VoiceProviderId.ANDROID_TTS, s.provider)
        assertEquals("", s.cloudVoiceId)
        assertEquals(2.0f, s.speechRate, 0.0001f)
    }
}
