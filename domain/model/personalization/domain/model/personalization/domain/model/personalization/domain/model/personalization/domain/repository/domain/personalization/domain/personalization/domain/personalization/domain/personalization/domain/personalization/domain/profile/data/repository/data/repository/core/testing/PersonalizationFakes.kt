package com.zelnix.ai.testing

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.personalization.AnswerMode
import com.zelnix.ai.domain.model.personalization.FormatStyle
import com.zelnix.ai.domain.model.personalization.Personality
import com.zelnix.ai.domain.model.personalization.PersonalizationSettings
import com.zelnix.ai.domain.model.personalization.ReplyLanguage
import com.zelnix.ai.domain.personalization.PersonalizationRules
import com.zelnix.ai.domain.repository.PersonalizationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/** Mirrors the real repository's rules, so ViewModel tests see realistic results. */
class FakePersonalizationRepository(
    initial: PersonalizationSettings = PersonalizationSettings()
) : PersonalizationRepository {

    private val state = MutableStateFlow(initial)

    /** When true, reading the settings throws, like a broken file would. */
    var failReads = false

    val current: PersonalizationSettings get() = state.value

    override val settings: Flow<PersonalizationSettings> = flow {
        if (failReads) throw IllegalStateException("boom")
        emitAll(state)
    }

    override suspend fun setPersonality(personality: Personality): DataResult<Unit> = change {
        it.copy(personality = personality)
    }

    override suspend fun setCustomCharacter(raw: String): DataResult<Unit> =
        text(raw, PersonalizationRules::prepareCharacter) { s, v -> s.copy(customCharacter = v) }

    override suspend fun setAnswerMode(mode: AnswerMode): DataResult<Unit> = change {
        it.copy(answerMode = mode)
    }

    override suspend fun setFormatStyle(style: FormatStyle): DataResult<Unit> = change {
        it.copy(formatStyle = style)
    }

    override suspend fun setUserName(raw: String): DataResult<Unit> =
        text(raw, PersonalizationRules::prepareName) { s, v -> s.copy(userName = v) }

    override suspend fun setCustomInstructions(raw: String): DataResult<Unit> =
        text(raw, PersonalizationRules::prepareInstructions) { s, v -> s.copy(customInstructions = v) }

    override suspend fun setPreferredLanguage(language: ReplyLanguage?): DataResult<Unit> = change {
        if (language == null) {
            it.copy(preferredLanguage = null, languageLocked = false)
        } else {
            it.copy(preferredLanguage = language)
        }
    }

    override suspend fun setLanguageLocked(locked: Boolean): DataResult<Unit> {
        if (locked && state.value.preferredLanguage == null) {
            return DataResult.Failed("Choose a reply language first, then turn Language Lock on.")
        }
        return change { it.copy(languageLocked = locked) }
    }

    override suspend fun resetAll(): DataResult<Unit> {
        state.value = PersonalizationSettings()
        return DataResult.Ok(Unit)
    }

    private fun change(transform: (PersonalizationSettings) -> PersonalizationSettings): DataResult<Unit> {
        state.value = transform(state.value)
        return DataResult.Ok(Unit)
    }

    private fun text(
        raw: String,
        prepare: (String) -> DataResult<String>,
        apply: (PersonalizationSettings, String) -> PersonalizationSettings
    ): DataResult<Unit> = when (val prepared = prepare(raw)) {
        is DataResult.Ok -> change { apply(it, prepared.value) }
        is DataResult.Failed -> prepared
    }
}
