package com.zelnix.ai.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.zelnix.ai.domain.memory.MemoryRules
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.personalization.AnswerMode
import com.zelnix.ai.domain.model.personalization.FormatStyle
import com.zelnix.ai.domain.model.personalization.Personality
import com.zelnix.ai.domain.model.personalization.PersonalizationSettings
import com.zelnix.ai.domain.model.personalization.ReplyLanguage
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.domain.personalization.PersonalizationRules
import com.zelnix.ai.domain.profile.ProfileManager
import com.zelnix.ai.domain.repository.PersonalizationRepository
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * Personalization in DataStore, one set of keys per profile. Every key name ends with "_" and the
 * profile name, which is how [DataStoreProfileKeyCleaner] finds a guest's settings to delete them.
 * Nothing secret is stored here, and the secret check runs before any text is saved.
 */
class DataStorePersonalizationRepository(
    private val dataStore: DataStore<Preferences>,
    private val profiles: ProfileManager
) : PersonalizationRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override val settings: Flow<PersonalizationSettings> =
        profiles.current.filterNotNull().flatMapLatest { profile ->
            dataStore.data
                .catch { error ->
                    if (error is IOException) emit(emptyPreferences()) else throw error
                }
                .map { toSettings(it, profile) }
        }.distinctUntilChanged()

    override suspend fun setPersonality(personality: Personality): DataResult<Unit> =
        write { prefs, profile -> prefs[Keys.personality(profile)] = personality.name }

    override suspend fun setCustomCharacter(raw: String): DataResult<Unit> =
        setText(raw, PersonalizationRules::prepareCharacter, Keys::character)

    override suspend fun setAnswerMode(mode: AnswerMode): DataResult<Unit> =
        write { prefs, profile -> prefs[Keys.answerMode(profile)] = mode.name }

    override suspend fun setFormatStyle(style: FormatStyle): DataResult<Unit> =
        write { prefs, profile -> prefs[Keys.formatStyle(profile)] = style.name }

    override suspend fun setUserName(raw: String): DataResult<Unit> =
        setText(raw, PersonalizationRules::prepareName, Keys::userName)

    override suspend fun setCustomInstructions(raw: String): DataResult<Unit> =
        setText(raw, PersonalizationRules::prepareInstructions, Keys::instructions)

    override suspend fun setPreferredLanguage(language: ReplyLanguage?): DataResult<Unit> =
        write { prefs, profile ->
            if (language == null) {
                prefs.remove(Keys.replyLanguage(profile))
                prefs.remove(Keys.languageLocked(profile))
            } else {
                prefs[Keys.replyLanguage(profile)] = language.name
            }
        }

    override suspend fun setLanguageLocked(locked: Boolean): DataResult<Unit> {
        var failure: String? = null
        val result = write { prefs, profile ->
            if (locked && ReplyLanguage.fromName(prefs[Keys.replyLanguage(profile)]) == null) {
                failure = "Choose a reply language first, then turn Language Lock on."
            } else {
                prefs[Keys.languageLocked(profile)] = locked
            }
        }
        return failure?.let { DataResult.Failed(it) } ?: result
    }

    override suspend fun resetAll(): DataResult<Unit> = write { prefs, profile ->
        Keys.all(profile).forEach { prefs.remove(it) }
    }

    private suspend fun setText(
        raw: String,
        prepare: (String) -> DataResult<String>,
        key: (ProfileId) -> Preferences.Key<String>
    ): DataResult<Unit> {
        val cleaned = when (val prepared = prepare(raw)) {
            is DataResult.Ok -> prepared.value
            is DataResult.Failed -> return prepared
        }
        return write { prefs, profile ->
            if (cleaned.isEmpty()) {
                prefs.remove(key(profile))
            } else {
                prefs[key(profile)] = cleaned
            }
        }
    }

    private fun toSettings(prefs: Preferences, profile: ProfileId): PersonalizationSettings {
        val preferred = ReplyLanguage.fromName(prefs[Keys.replyLanguage(profile)])
        return PersonalizationSettings(
            personality = Personality.fromName(prefs[Keys.personality(profile)]) ?: Personality.DEFAULT,
            customCharacter = clean(prefs[Keys.character(profile)], PersonalizationRules.CHARACTER_MAX),
            answerMode = AnswerMode.fromName(prefs[Keys.answerMode(profile)]) ?: AnswerMode.BALANCED,
            formatStyle = FormatStyle.fromName(prefs[Keys.formatStyle(profile)]) ?: FormatStyle.DEFAULT,
            userName = clean(prefs[Keys.userName(profile)], PersonalizationRules.NAME_MAX),
            customInstructions = clean(prefs[Keys.instructions(profile)], PersonalizationRules.INSTRUCTIONS_MAX),
            preferredLanguage = preferred,
            languageLocked = (prefs[Keys.languageLocked(profile)] ?: false) && preferred != null
        )
    }

    // A damaged file can never put an oversized or multi-line value into a prompt.
    private fun clean(raw: String?, max: Int): String =
        MemoryRules.flatten(raw.orEmpty()).take(max).trimEnd()

    private suspend fun write(block: (MutablePreferences, ProfileId) -> Unit): DataResult<Unit> = try {
        val profile = profiles.awaitProfile()
        dataStore.edit { block(it, profile) }
        DataResult.Ok(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        DataResult.Failed("Could not save your settings.")
    }

    private object Keys {
        fun personality(p: ProfileId) = stringPreferencesKey("personality_${p.name}")
        fun character(p: ProfileId) = stringPreferencesKey("character_${p.name}")
        fun answerMode(p: ProfileId) = stringPreferencesKey("answer_mode_${p.name}")
        fun formatStyle(p: ProfileId) = stringPreferencesKey("format_style_${p.name}")
        fun userName(p: ProfileId) = stringPreferencesKey("user_name_${p.name}")
        fun instructions(p: ProfileId) = stringPreferencesKey("instructions_${p.name}")
        fun replyLanguage(p: ProfileId) = stringPreferencesKey("reply_language_${p.name}")
        fun languageLocked(p: ProfileId) = booleanPreferencesKey("language_locked_${p.name}")

        fun all(p: ProfileId): List<Preferences.Key<*>> = listOf(
            personality(p), character(p), answerMode(p), formatStyle(p),
            userName(p), instructions(p), replyLanguage(p), languageLocked(p)
        )
    }
}
