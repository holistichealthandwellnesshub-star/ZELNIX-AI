package com.zelnix.ai.domain.voice

import kotlinx.coroutines.flow.Flow

/** Persists non-secret voice preferences; credentials are stored separately in SecretStore. */
interface VoiceSettingsRepository {
    val settings: Flow<VoiceSettings>
    suspend fun save(settings: VoiceSettings): VoiceSettingsResult
    suspend fun saveElevenLabsApiKey(apiKey: String): VoiceSettingsResult
    suspend fun hasElevenLabsApiKey(): Boolean
    suspend fun clearElevenLabsApiKey()
}
