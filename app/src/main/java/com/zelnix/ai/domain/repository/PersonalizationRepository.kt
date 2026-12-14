package com.zelnix.ai.domain.repository

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.personalization.AnswerMode
import com.zelnix.ai.domain.model.personalization.FormatStyle
import com.zelnix.ai.domain.model.personalization.Personality
import com.zelnix.ai.domain.model.personalization.PersonalizationSettings
import com.zelnix.ai.domain.model.personalization.ReplyLanguage
import kotlinx.coroutines.flow.Flow

/** Personalization of the active profile. Text setters validate, so screens cannot skip the rules. */
interface PersonalizationRepository {
    val settings: Flow<PersonalizationSettings>

    suspend fun setPersonality(personality: Personality): DataResult<Unit>

    /** A blank value clears it. */
    suspend fun setCustomCharacter(raw: String): DataResult<Unit>

    suspend fun setAnswerMode(mode: AnswerMode): DataResult<Unit>

    suspend fun setFormatStyle(style: FormatStyle): DataResult<Unit>

    /** A blank value clears it. */
    suspend fun setUserName(raw: String): DataResult<Unit>

    /** A blank value clears it. */
    suspend fun setCustomInstructions(raw: String): DataResult<Unit>

    /** Null clears the language and also turns Language Lock off. */
    suspend fun setPreferredLanguage(language: ReplyLanguage?): DataResult<Unit>

    /** Turning the lock on fails while no language is chosen. */
    suspend fun setLanguageLocked(locked: Boolean): DataResult<Unit>

    /** Puts every personalization setting of the active profile back to its default. */
    suspend fun resetAll(): DataResult<Unit>
}
