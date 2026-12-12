package com.zelnix.ai.domain.ai

import com.zelnix.ai.domain.model.ai.AiStatus
import com.zelnix.ai.domain.repository.AiSettingsRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first

/** Reads the current AI status. Returns null if the settings cannot be read. */
fun interface AiStatusSource {
    suspend fun read(): AiStatus?
}

class AiStatusReader(
    private val router: AiRouter,
    private val settings: AiSettingsRepository
) : AiStatusSource {

    override suspend fun read(): AiStatus? = try {
        val current = settings.settings.first()
        val provider = current.selectedProvider
        AiStatus(
            providerName = provider.displayName,
            model = current.modelFor(provider),
            hasKey = provider in router.configuredProviders()
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}
