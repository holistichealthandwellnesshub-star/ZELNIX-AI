package com.zelnix.ai.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiSettings
import com.zelnix.ai.domain.model.ai.ModelNames
import com.zelnix.ai.domain.repository.AiSettingsRepository
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** AI settings in Jetpack DataStore. No secrets are stored here: API keys live in the SecretStore. */
class DataStoreAiSettingsRepository(
    private val dataStore: DataStore<Preferences>
) : AiSettingsRepository {

    // A read failure shows default settings instead of crashing the app.
    override val settings: Flow<AiSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs -> toSettings(prefs) }

    override suspend fun setSelectedProvider(provider: AiProviderId): DataResult<Unit> =
        write { it[SELECTED] = provider.name }

    override suspend fun setModel(provider: AiProviderId, model: String): DataResult<Unit> {
        val trimmed = model.trim()
        if (trimmed.isNotEmpty() && !ModelNames.isValid(trimmed)) {
            return DataResult.Failed(
                "Model names cannot contain spaces or be longer than ${ModelNames.MAX_LENGTH} characters."
            )
        }
        val key = modelKey(provider)
        return write { prefs ->
            prefs.remove(key)
            if (trimmed.isNotEmpty()) prefs[key] = trimmed
        }
    }

    override suspend fun setFallbackEnabled(enabled: Boolean): DataResult<Unit> =
        write { it[FALLBACK] = enabled }

    private fun toSettings(prefs: Preferences): AiSettings {
        val models = mutableMapOf<AiProviderId, String>()
        for (provider in AiProviderId.entries) {
            val stored = prefs[modelKey(provider)]
            if (!stored.isNullOrBlank()) models[provider] = stored
        }
        return AiSettings(
            selectedProvider = AiProviderId.fromName(prefs[SELECTED]) ?: AiProviderId.OPENAI,
            models = models,
            fallbackEnabled = prefs[FALLBACK] ?: false
        )
    }

    private suspend fun write(block: (MutablePreferences) -> Unit): DataResult<Unit> = try {
        dataStore.edit { block(it) }
        DataResult.Ok(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        DataResult.Failed("Could not save settings.")
    }

    private companion object {
        val SELECTED = stringPreferencesKey("selected_provider")
        val FALLBACK = booleanPreferencesKey("fallback_enabled")
        fun modelKey(provider: AiProviderId) = stringPreferencesKey("model_${provider.name}")
    }
}
