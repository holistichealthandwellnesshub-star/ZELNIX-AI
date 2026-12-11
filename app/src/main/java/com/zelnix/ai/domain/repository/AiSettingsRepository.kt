package com.zelnix.ai.domain.repository

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiSettings
import kotlinx.coroutines.flow.Flow

interface AiSettingsRepository {
    val settings: Flow<AiSettings>

    suspend fun setSelectedProvider(provider: AiProviderId): DataResult<Unit>

    /** A blank [model] clears the custom choice, so the suggested model is used again. */
    suspend fun setModel(provider: AiProviderId, model: String): DataResult<Unit>

    suspend fun setFallbackEnabled(enabled: Boolean): DataResult<Unit>
}
