package com.zelnix.ai.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.repository.WakeSettingsRepository
import com.zelnix.ai.domain.voice.WakePhrases
import com.zelnix.ai.domain.voice.WakeSettings
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Custom wake phrases in DataStore, one per line. Nothing secret is stored here. */
class DataStoreWakeSettingsRepository(
    private val dataStore: DataStore<Preferences>
) : WakeSettingsRepository {

    override val settings: Flow<WakeSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { WakeSettings(decode(it[PHRASES])) }

    override suspend fun addPhrase(raw: String): DataResult<Unit> {
        val phrase = WakePhrases.validateCustom(raw) ?: return DataResult.Failed(
            "Use ${WakePhrases.MIN_CHARS} to ${WakePhrases.MAX_CHARS} characters and at most " +
                "${WakePhrases.MAX_WORDS} words, with at least one letter."
        )
        var failure: String? = null
        val result = write { prefs ->
            val current = decode(prefs[PHRASES])
            when {
                phrase in WakePhrases.DEFAULTS || phrase in current ->
                    failure = "That phrase is already active."
                current.size >= WakePhrases.MAX_CUSTOM ->
                    failure = "You can add up to ${WakePhrases.MAX_CUSTOM} custom phrases."
                else -> store(prefs, current + phrase)
            }
        }
        return failure?.let { DataResult.Failed(it) } ?: result
    }

    override suspend fun removePhrase(phrase: String): DataResult<Unit> {
        val target = WakePhrases.normalize(phrase)
        var failure: String? = null
        val result = write { prefs ->
            val current = decode(prefs[PHRASES])
            if (target !in current) {
                failure = "That phrase is not in your list."
            } else {
                store(prefs, current - target)
            }
        }
        return failure?.let { DataResult.Failed(it) } ?: result
    }

    private fun decode(raw: String?): List<String> =
        raw.orEmpty().split('\n')
            .mapNotNull { WakePhrases.validateCustom(it) }
            .filterNot { it in WakePhrases.DEFAULTS }
            .distinct()
            .take(WakePhrases.MAX_CUSTOM)

    private fun store(prefs: MutablePreferences, phrases: List<String>) {
        if (phrases.isEmpty()) prefs.remove(PHRASES) else prefs[PHRASES] = phrases.joinToString("\n")
    }

    private suspend fun write(block: (MutablePreferences) -> Unit): DataResult<Unit> = try {
        dataStore.edit { block(it) }
        DataResult.Ok(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        DataResult.Failed("Could not save wake phrases.")
    }

    private companion object {
        val PHRASES = stringPreferencesKey("wake_custom_phrases")
    }
}
