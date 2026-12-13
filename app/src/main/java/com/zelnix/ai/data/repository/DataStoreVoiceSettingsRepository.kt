package com.zelnix.ai.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.ai.ModelNames
import com.zelnix.ai.domain.repository.VoiceSettingsRepository
import com.zelnix.ai.domain.voice.SpeechRates
import com.zelnix.ai.domain.voice.VoiceIds
import com.zelnix.ai.domain.voice.VoiceLanguage
import com.zelnix.ai.domain.voice.VoiceProviderId
import com.zelnix.ai.domain.voice.VoiceSettings
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Voice settings in DataStore. No secrets are stored here. */
class DataStoreVoiceSettingsRepository(
    private val dataStore: DataStore<Preferences>
) : VoiceSettingsRepository {

    // A read failure shows default settings instead of crashing the app.
    override val settings: Flow<VoiceSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { toSettings(it) }

    override suspend fun setLanguage(language: VoiceLanguage): DataResult<Unit> =
        write { it[LANGUAGE] = language.name }

    override suspend fun setSpeechRate(rate: Float): DataResult<Unit> {
        if (!SpeechRates.isValid(rate)) {
            return DataResult.Failed(
                "Speed must be between ${SpeechRates.MIN} and ${SpeechRates.MAX}."
            )
        }
        return write { it[RATE] = rate }
    }

    override suspend fun setProvider(provider: VoiceProviderId): DataResult<Unit> =
        write { it[PROVIDER] = provider.name }

    override suspend fun setCloudVoiceId(id: String): DataResult<Unit> {
        val trimmed = id.trim()
        if (trimmed.isNotEmpty() && !VoiceIds.isValid(trimmed)) {
            return DataResult.Failed(
                "A voice ID may contain only letters, digits, - and _ (up to ${VoiceIds.MAX_LENGTH} characters)."
            )
        }
        return write {
            it.remove(VOICE_ID)
            if (trimmed.isNotEmpty()) it[VOICE_ID] = trimmed
        }
    }

    override suspend fun setCloudModel(model: String): DataResult<Unit> {
        val trimmed = model.trim()
        if (trimmed.isNotEmpty() && !ModelNames.isValid(trimmed)) {
            return DataResult.Failed(
                "Model names cannot contain spaces or be longer than ${ModelNames.MAX_LENGTH} characters."
            )
        }
        return write {
            it.remove(MODEL)
            if (trimmed.isNotEmpty()) it[MODEL] = trimmed
        }
    }

    private fun toSettings(prefs: Preferences): VoiceSettings {
        val voiceId = prefs[VOICE_ID]?.takeIf { VoiceIds.isValid(it) }.orEmpty()
        val model = prefs[MODEL]?.takeIf { ModelNames.isValid(it) } ?: VoiceSettings.DEFAULT_CLOUD_MODEL
        return VoiceSettings(
            language = VoiceLanguage.fromName(prefs[LANGUAGE]) ?: VoiceLanguage.SYSTEM,
            speechRate = SpeechRates.clamp(prefs[RATE] ?: SpeechRates.DEFAULT),
            provider = VoiceProviderId.fromName(prefs[PROVIDER]) ?: VoiceProviderId.ANDROID_TTS,
            cloudVoiceId = voiceId,
            cloudModel = model
        )
    }

    private suspend fun write(block: (MutablePreferences) -> Unit): DataResult<Unit> = try {
        dataStore.edit { block(it) }
        DataResult.Ok(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        DataResult.Failed("Could not save voice settings.")
    }

    private companion object {
        val LANGUAGE = stringPreferencesKey("voice_language")
        val RATE = floatPreferencesKey("speech_rate")
        val PROVIDER = stringPreferencesKey("voice_provider")
        val VOICE_ID = stringPreferencesKey("cloud_voice_id")
        val MODEL = stringPreferencesKey("cloud_model")
    }
}
