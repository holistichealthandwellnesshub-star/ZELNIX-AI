package com.zelnix.ai.domain.repository

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.voice.VoiceLanguage
import com.zelnix.ai.domain.voice.VoiceProviderId
import com.zelnix.ai.domain.voice.VoiceSettings
import kotlinx.coroutines.flow.Flow

interface VoiceSettingsRepository {
    val settings: Flow<VoiceSettings>

    suspend fun setLanguage(language: VoiceLanguage): DataResult<Unit>

    /** Rejects values outside 0.5 to 2.0. */
    suspend fun setSpeechRate(rate: Float): DataResult<Unit>

    suspend fun setProvider(provider: VoiceProviderId): DataResult<Unit>

    /** A blank [id] clears the voice ID. */
    suspend fun setCloudVoiceId(id: String): DataResult<Unit>

    /** A blank [model] resets to the suggested model. */
    suspend fun setCloudModel(model: String): DataResult<Unit>
}
