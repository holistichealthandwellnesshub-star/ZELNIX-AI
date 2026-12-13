package com.zelnix.ai.data.remote.gemini

import com.zelnix.ai.data.remote.AiErrorMapper
import com.zelnix.ai.data.remote.KeyCheck
import com.zelnix.ai.data.remote.NetworkFactory
import com.zelnix.ai.data.remote.checkApiKey
import com.zelnix.ai.data.remote.rawErrorBody
import com.zelnix.ai.data.remote.safeAiCall
import com.zelnix.ai.data.remote.validateRequest
import com.zelnix.ai.domain.model.ai.AiError
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiRequest
import com.zelnix.ai.domain.model.ai.AiResponse
import com.zelnix.ai.domain.model.ai.AiResult
import com.zelnix.ai.domain.model.ai.AiRole
import com.zelnix.ai.domain.repository.AiProviderClient
import kotlinx.serialization.SerializationException
import okhttp3.OkHttpClient

/** Google Gemini (Generative Language API) client. */
class GeminiClient(
    baseUrl: String = DEFAULT_BASE_URL,
    okHttpClient: OkHttpClient = NetworkFactory.defaultOkHttpClient()
) : AiProviderClient {

    private val api: GeminiApi =
        NetworkFactory.retrofit(baseUrl, okHttpClient).create(GeminiApi::class.java)

    override val id: AiProviderId = AiProviderId.GEMINI

    override suspend fun generate(apiKey: String, request: AiRequest): AiResult<AiResponse> {
        val key = when (val check = checkApiKey(id, apiKey)) {
            is KeyCheck.Bad -> return AiResult.Failure(check.error)
            is KeyCheck.Ok -> check.key
        }
        validateRequest(id, request)?.let { return AiResult.Failure(it) }

        return safeAiCall<AiResponse>(id) {
            val model = request.model.trim().removePrefix("models/")

            val systemText = buildList {
                request.systemPrompt?.takeIf { it.isNotBlank() }?.let { add(it) }
                request.messages.filter { it.role == AiRole.SYSTEM }.forEach { add(it.content) }
            }.joinToString("\n\n")

            val contents = request.messages
                .filter { it.role != AiRole.SYSTEM }
                .map {
                    GeminiContent(
                        role = if (it.role == AiRole.ASSISTANT) "model" else "user",
                        parts = listOf(GeminiPart(it.content))
                    )
                }

            val body = GeminiGenerateRequest(
                contents = contents,
                systemInstruction = systemText.takeIf { it.isNotBlank() }
                    ?.let { GeminiContent(parts = listOf(GeminiPart(it))) },
                generationConfig = request.temperature?.let { GeminiGenerationConfig(it) }
            )

            val response = api.generate(key, model, body)
            if (!response.isSuccessful) {
                return@safeAiCall failure(response.code(), rawErrorBody(response), key)
            }

            val parsed = response.body()
            val candidate = parsed?.candidates?.firstOrNull()
            val text = candidate?.content?.parts
                ?.mapNotNull { it.text }
                ?.joinToString("")
                ?.takeIf { it.isNotBlank() }

            if (text != null) {
                return@safeAiCall AiResult.Success(AiResponse(text, id, model))
            }

            val blockReason = parsed?.promptFeedback?.blockReason
            val finishReason = candidate?.finishReason
            when {
                blockReason != null -> AiResult.Failure(
                    AiError.BadRequest(id, "The request was blocked ($blockReason).")
                )
                finishReason != null && finishReason != "STOP" -> AiResult.Failure(
                    AiError.BadRequest(id, "The reply was stopped ($finishReason).")
                )
                else -> AiResult.Failure(AiError.InvalidResponse(id))
            }
        }
    }

    override suspend fun listModels(apiKey: String): AiResult<List<String>> {
        val key = when (val check = checkApiKey(id, apiKey)) {
            is KeyCheck.Bad -> return AiResult.Failure(check.error)
            is KeyCheck.Ok -> check.key
        }
        return safeAiCall<List<String>>(id) {
            val response = api.models(key, PAGE_SIZE)
            if (!response.isSuccessful) {
                return@safeAiCall failure(response.code(), rawErrorBody(response), key)
            }
            val models = response.body()?.models
                ?.filter { "generateContent" in it.supportedGenerationMethods }
                ?.map { it.name.removePrefix("models/") }
                .orEmpty()
            if (models.isEmpty()) {
                AiResult.Failure(AiError.InvalidResponse(id))
            } else {
                AiResult.Success(models.distinct().sorted())
            }
        }
    }

    private fun failure(httpCode: Int, raw: String?, key: String): AiResult.Failure =
        AiResult.Failure(AiErrorMapper.fromHttp(id, httpCode, errorMessage(raw), key))

    private fun errorMessage(raw: String?): String? {
        if (raw == null) return null
        return try {
            NetworkFactory.json.decodeFromString(GeminiErrorEnvelope.serializer(), raw).error?.message
        } catch (e: SerializationException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/"
        private const val PAGE_SIZE = 1000
    }
}
