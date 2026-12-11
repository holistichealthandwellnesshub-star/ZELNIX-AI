package com.zelnix.ai.data.voice

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.zelnix.ai.domain.repository.SecretStore
import com.zelnix.ai.domain.voice.VoiceProvider
import com.zelnix.ai.domain.voice.VoiceSettings
import com.zelnix.ai.domain.voice.VoiceSettingsRepository
import com.zelnix.ai.domain.voice.VoiceSettingsResult
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** DataStore-backed voice preferences. ElevenLabs keys never enter DataStore. */
class DataStoreVoiceSettingsRepository(
    private val dataStore: DataStore<Preferences>,
    private val secrets: SecretStore
) : VoiceSettingsRepository {

    override val settings: Flow<VoiceSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            VoiceSettings(
                languageTag = prefs[LANGUAGE] ?: DEFAULT_LANGUAGE,
                speechRate = prefs[RATE] ?: 1.0f,
                provider = runCatching {
                    VoiceProvider.valueOf(prefs[PROVIDER] ?: VoiceProvider.ANDROID.name)
                }.getOrDefault(VoiceProvider.ANDROID),
                elevenLabsVoiceId = prefs[VOICE_ID] ?: ""
            ).validated()
        }

    override suspend fun save(settings: VoiceSettings): VoiceSettingsResult = try {
        val safe = settings.validated()
        dataStore.edit { prefs ->
            prefs[LANGUAGE] = safe.languageTag
            prefs[RATE] = safe.speechRate
            prefs[PROVIDER] = safe.provider.name
            prefs[VOICE_ID] = safe.elevenLabsVoiceId
        }
        VoiceSettingsResult.Saved
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: IOException) {
        VoiceSettingsResult.Failed("Could not save voice settings.")
    }

    override suspend fun saveElevenLabsApiKey(apiKey: String): VoiceSettingsResult {
        val clean = apiKey.trim()
        if (clean.length !in 10..512 || clean.any { it.isWhitespace() }) {
            return VoiceSettingsResult.Failed("Enter a valid ElevenLabs API key.")
        }
        val stored = withContext(Dispatchers.IO) {
            secrets.put(ELEVENLABS_API_KEY, clean)
        }
        return if (stored) VoiceSettingsResult.Saved
        else VoiceSettingsResult.Failed("The API key could not be encrypted and saved.")
    }

    override suspend fun hasElevenLabsApiKey(): Boolean = withContext(Dispatchers.IO) {
        secrets.has(ELEVENLABS_API_KEY) && !secrets.get(ELEVENLABS_API_KEY).isNullOrBlank()
    }

    override suspend fun clearElevenLabsApiKey() {
        withContext(Dispatchers.IO) { secrets.delete(ELEVENLABS_API_KEY) }
    }

    private companion object {
        const val DEFAULT_LANGUAGE = "en-IN"
        const val ELEVENLABS_API_KEY = "voice.elevenlabs.api_key"
        val LANGUAGE = stringPreferencesKey("voice_language_tag")
        val RATE = floatPreferencesKey("voice_speech_rate")
        val PROVIDER = stringPreferencesKey("voice_provider")
        val VOICE_ID = stringPreferencesKey("voice_elevenlabs_voice_id")
    }
}
