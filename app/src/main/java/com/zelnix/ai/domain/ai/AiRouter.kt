package com.zelnix.ai.domain.ai

import com.zelnix.ai.domain.model.ai.AiError
import com.zelnix.ai.domain.model.ai.AiMessage
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiRequest
import com.zelnix.ai.domain.model.ai.AiResponse
import com.zelnix.ai.domain.model.ai.AiResult
import com.zelnix.ai.domain.model.ai.AiRole
import com.zelnix.ai.domain.model.ai.AiSettings
import com.zelnix.ai.domain.model.ai.RoutedResponse
import com.zelnix.ai.domain.repository.AiProviderClient
import com.zelnix.ai.domain.repository.AiSettingsRepository
import com.zelnix.ai.domain.repository.SecretStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Only transient provider-side failures justify trying another provider. */
fun AiError.allowsFallback(): Boolean =
    this is AiError.Timeout || this is AiError.RateLimited || this is AiError.ServerError

/**
 * Sends requests to the selected provider, using stored keys and settings.
 * Fallback happens only when the user enabled it and the failure [allowsFallback].
 * Secret reads run on [ioDispatcher] because they touch the Android Keystore.
 */
class AiRouter(
    clients: List<AiProviderClient>,
    private val secrets: SecretStore,
    private val settingsRepository: AiSettingsRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val clientById = clients.associateBy { it.id }

    suspend fun send(
        messages: List<AiMessage>,
        systemPrompt: String?,
        temperature: Double? = null
    ): AiResult<RoutedResponse> {
        val settings = settingsRepository.settings.first()
        val primary = settings.selectedProvider

        val first = attempt(primary, settings, messages, systemPrompt, temperature)
        if (first is AiResult.Success) return AiResult.Success(RoutedResponse(first.value))

        val primaryError = (first as AiResult.Failure).error
        if (!settings.fallbackEnabled || !primaryError.allowsFallback()) {
            return AiResult.Failure(primaryError)
        }

        for (candidate in settings.otherProviders()) {
            val second = attempt(candidate, settings, messages, systemPrompt, temperature)
            if (second is AiResult.Success) {
                return AiResult.Success(
                    RoutedResponse(second.value, fellBackFrom = primary, primaryError = primaryError)
                )
            }
        }
        return AiResult.Failure(primaryError)
    }

    /** Providers that have a stored key. Says nothing about whether the key works. */
    suspend fun configuredProviders(): Set<AiProviderId> = withContext(ioDispatcher) {
        AiProviderId.entries.filter { secrets.has(it.secretKey) }.toSet()
    }

    suspend fun listModels(provider: AiProviderId): AiResult<List<String>> {
        val client = clientById[provider] ?: return missingClient(provider)
        val key = apiKey(provider) ?: return AiResult.Failure(AiError.NotConfigured(provider))
        return client.listModels(key)
    }

    /** Proves the key works. Does not prove the chosen model name works; use [testModel]. */
    suspend fun testConnection(provider: AiProviderId): AiResult<Unit> {
        val client = clientById[provider] ?: return missingClient(provider)
        val key = apiKey(provider) ?: return AiResult.Failure(AiError.NotConfigured(provider))
        return client.testConnection(key)
    }

    /** Sends one tiny real request with the chosen model. Uses a few tokens of the user's quota. */
    suspend fun testModel(provider: AiProviderId): AiResult<AiResponse> {
        val settings = settingsRepository.settings.first()
        val probe = listOf(AiMessage(AiRole.USER, "Reply with the single word OK."))
        return attempt(provider, settings, probe, systemPrompt = null, temperature = null)
    }

    private suspend fun attempt(
        provider: AiProviderId,
        settings: AiSettings,
        messages: List<AiMessage>,
        systemPrompt: String?,
        temperature: Double?
    ): AiResult<AiResponse> {
        val client = clientById[provider] ?: return missingClient(provider)
        val key = apiKey(provider) ?: return AiResult.Failure(AiError.NotConfigured(provider))
        val request = AiRequest(
            model = settings.modelFor(provider),
            messages = messages,
            systemPrompt = systemPrompt,
            temperature = temperature
        )
        return client.generate(key, request)
    }

    private suspend fun apiKey(provider: AiProviderId): String? =
        withContext(ioDispatcher) { secrets.get(provider.secretKey) }

    private fun missingClient(provider: AiProviderId): AiResult.Failure =
        AiResult.Failure(AiError.Unknown("No client for ${provider.name}."))
}
