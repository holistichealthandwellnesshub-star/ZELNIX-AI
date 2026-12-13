package com.zelnix.ai.data.remote.openai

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

/** OpenAI Chat Completions client. */
class OpenAiClient(
    baseUrl: String = DEFAULT_BASE_URL,
    okHttpClient: OkHttpClient = NetworkFactory.defaultOkHttpClient()
) : AiProviderClient {

    private val api: OpenAiApi =
        NetworkFactory.retrofit(baseUrl, okHttpClient).create(OpenAiApi::class.java)

    override val id: AiProviderId = AiProviderId.OPENAI

    override suspend fun generate(apiKey: String, request: AiRequest): AiResult<AiResponse> {
        val key = when (val check = checkApiKey(id, apiKey)) {
            is KeyCheck.Bad -> return AiResult.Failure(check.error)
            is KeyCheck.Ok -> check.key
        }
        validateRequest(id, request)?.let { return AiResult.Failure(it) }

        return safeAiCall<AiResponse>(id) {
            val messages = buildList {
                request.systemPrompt?.takeIf { it.isNotBlank() }
                    ?.let { add(OpenAiMessage("system", it)) }
                request.messages.forEach { add(OpenAiMessage(it.role.wireName(), it.content)) }
            }
            val body = OpenAiChatRequest(
                model = request.model.trim(),
                messages = messages,
                temperature = request.temperature
            )
            val response = api.chat("Bearer $key", body)
            if (!response.isSuccessful) {
                return@safeAiCall failure(response.code(), rawErrorBody(response), key)
            }
            val parsed = response.body()
            val text = parsed?.choices?.firstOrNull()?.message?.content
            if (text.isNullOrBlank()) {
                AiResult.Failure(AiError.InvalidResponse(id))
            } else {
                AiResult.Success(AiResponse(text, id, parsed.model ?: body.model))
            }
        }
    }

    override suspend fun listModels(apiKey: String): AiResult<List<String>> {
        val key = when (val check = checkApiKey(id, apiKey)) {
            is KeyCheck.Bad -> return AiResult.Failure(check.error)
            is KeyCheck.Ok -> check.key
        }
        return safeAiCall<List<String>>(id) {
            val response = api.models("Bearer $key")
            if (!response.isSuccessful) {
                return@safeAiCall failure(response.code(), rawErrorBody(response), key)
            }
            val ids = response.body()?.data?.map { it.id }.orEmpty()
            if (ids.isEmpty()) {
                AiResult.Failure(AiError.InvalidResponse(id))
            } else {
                val chat = ids.filter(::looksLikeChatModel)
                AiResult.Success((chat.ifEmpty { ids }).distinct().sorted())
            }
        }
    }

    private fun failure(httpCode: Int, raw: String?, key: String): AiResult.Failure =
        AiResult.Failure(AiErrorMapper.fromHttp(id, httpCode, errorMessage(raw), key))

    private fun errorMessage(raw: String?): String? {
        if (raw == null) return null
        return try {
            NetworkFactory.json.decodeFromString(OpenAiErrorEnvelope.serializer(), raw).error?.message
        } catch (e: SerializationException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    private fun AiRole.wireName(): String = when (this) {
        AiRole.SYSTEM -> "system"
        AiRole.USER -> "user"
        AiRole.ASSISTANT -> "assistant"
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.openai.com/v1/"

        private val CHAT_PREFIXES = listOf("gpt-", "chatgpt-")
        private val O_SERIES = Regex("^o\\d.*")
        private val EXCLUDED = listOf(
            "embedding", "whisper", "tts", "dall-e", "moderation",
            "audio", "realtime", "transcribe", "image", "search", "instruct"
        )

        /**
         * Heuristic only: OpenAI's model list does not say which models chat. If the filter
         * ever hides a usable model, the user can still type any model name by hand.
         */
        fun looksLikeChatModel(modelId: String): Boolean {
            val lower = modelId.lowercase()
            val prefixOk = CHAT_PREFIXES.any { lower.startsWith(it) } || O_SERIES.matches(lower)
            return prefixOk && EXCLUDED.none { lower.contains(it) }
        }
    }
}
