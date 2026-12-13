package com.zelnix.ai.domain.repository

import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiRequest
import com.zelnix.ai.domain.model.ai.AiResponse
import com.zelnix.ai.domain.model.ai.AiResult

/** One AI provider. The API key is passed per call, so the client never stores it. */
interface AiProviderClient {
    val id: AiProviderId

    /** Sends a real request. Never returns invented text. */
    suspend fun generate(apiKey: String, request: AiRequest): AiResult<AiResponse>

    /** Lists model names the key can use. */
    suspend fun listModels(apiKey: String): AiResult<List<String>>

    /** Cheap connection check (uses [listModels], no tokens). Proves the key, not a model. */
    suspend fun testConnection(apiKey: String): AiResult<Unit> =
        when (val result = listModels(apiKey)) {
            is AiResult.Success -> AiResult.Success(Unit)
            is AiResult.Failure -> result
        }
}
