package com.zelnix.ai.domain.repository

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.voice.WakeSettings
import kotlinx.coroutines.flow.Flow

interface WakeSettingsRepository {
    val settings: Flow<WakeSettings>

    /** Rejects invalid, duplicate and surplus phrases with a message that is safe to show. */
    suspend fun addPhrase(raw: String): DataResult<Unit>

    suspend fun removePhrase(phrase: String): DataResult<Unit>
}
