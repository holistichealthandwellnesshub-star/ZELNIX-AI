package com.zelnix.ai.domain.ai

import com.zelnix.ai.domain.model.ai.AiError
import com.zelnix.ai.domain.model.ai.AiMessage
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiResult
import com.zelnix.ai.domain.model.ai.AiRole
import com.zelnix.ai.domain.model.ai.AiSettings
import com.zelnix.ai.domain.model.ai.RoutedResponse
import com.zelnix.ai.testing.FakeAiClient
import com.zelnix.ai.testing.FakeSecretStore
import com.zelnix.ai.testing.FakeSettingsRepository
import com.zelnix.ai.testing.okResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiRouterTest {

    private val serverError = AiResult.Failure(AiError.ServerError(AiProviderId.OPENAI, 503))
    private val messages = listOf(AiMessage(AiRole.USER, "Hello"))

    private val openAi = FakeAiClient(AiProviderId.OPENAI, okResponse("from openai", AiProviderId.OPENAI, "o-model"))
    private val gemini = FakeAiClient(AiProviderId.GEMINI, okResponse("from gemini", AiProviderId.GEMINI, "g-model"))

    private fun router(
        settings: AiSettings = AiSettings(),
        keys: Map<String, String> = mapOf(
            AiProviderId.OPENAI.secretKey to "sk-openai",
            AiProviderId.GEMINI.secretKey to "g-key"
        )
    ) = AiRouter(
        clients = listOf(openAi, gemini),
        secrets = FakeSecretStore(keys),
        settingsRepository = FakeSettingsRepository(settings),
        ioDispatcher = Dispatchers.Unconfined
    )

    private fun send(router: AiRouter) = runBlocking { router.send(messages, "sys") }

    @Test
    fun usesSelectedProviderKeyAndModel() {
        val settings = AiSettings(
            selectedProvider = AiProviderId.OPENAI,
            models = mapOf(AiProviderId.OPENAI to "my-model")
        )
        val result = send(router(settings)) as AiResult.Success
        assertEquals("from openai", result.value.response.text)
        assertFalse(result.value.usedFallback)
        assertEquals("sk-openai", openAi.lastKey)
        assertEquals("my-model", openAi.lastRequest?.model)
        assertEquals("sys", openAi.lastRequest?.systemPrompt)
        assertEquals(0, gemini.calls)
    }

    @Test
    fun missingKeyIsNotConfiguredAndMakesNoCall() {
        val result = send(router(keys = emptyMap()))
        assertEquals(
            AiError.NotConfigured(AiProviderId.OPENAI),
            (result as AiResult.Failure).error
        )
        assertEquals(0, openAi.calls)
        assertEquals(0, gemini.calls)
    }

    @Test
    fun noFallbackWhenDisabled() {
        openAi.result = serverError
        val result = send(router(AiSettings(fallbackEnabled = false)))
        assertTrue(result is AiResult.Failure)
        assertEquals(0, gemini.calls)
    }

    @Test
    fun fallbackWhenEnabledAndErrorIsTransient() {
        openAi.result = serverError
        val result = send(router(AiSettings(fallbackEnabled = true))) as AiResult.Success
        val routed: RoutedResponse = result.value
        assertEquals("from gemini", routed.response.text)
        assertTrue(routed.usedFallback)
        assertEquals(AiProviderId.OPENAI, routed.fellBackFrom)
        assertEquals(AiError.ServerError(AiProviderId.OPENAI, 503), routed.primaryError)
        assertEquals(AiProviderId.GEMINI.suggestedModel, gemini.lastRequest?.model)
    }

    @Test
    fun noFallbackForNonTransientErrors() {
        openAi.result = AiResult.Failure(AiError.Unauthorized(AiProviderId.OPENAI))
        val result = send(router(AiSettings(fallbackEnabled = true)))
        assertEquals(
            AiError.Unauthorized(AiProviderId.OPENAI),
            (result as AiResult.Failure).error
        )
        assertEquals(0, gemini.calls)
    }

    @Test
    fun fallbackSkippedWhenOtherProviderHasNoKey() {
        openAi.result = serverError
        val keys = mapOf(AiProviderId.OPENAI.secretKey to "sk-openai")
        val result = send(router(AiSettings(fallbackEnabled = true), keys))
        assertEquals(
            AiError.ServerError(AiProviderId.OPENAI, 503),
            (result as AiResult.Failure).error
        )
        assertEquals(0, gemini.calls)
    }

    @Test
    fun whenFallbackAlsoFailsThePrimaryErrorIsReported() {
        openAi.result = serverError
        gemini.result = AiResult.Failure(AiError.Timeout)
        val result = send(router(AiSettings(fallbackEnabled = true)))
        assertEquals(
            AiError.ServerError(AiProviderId.OPENAI, 503),
            (result as AiResult.Failure).error
        )
        assertEquals(1, gemini.calls)
    }

    @Test
    fun allowsFallbackOnlyForTransientErrors() {
        val p = AiProviderId.OPENAI
        assertTrue(AiError.Timeout.allowsFallback())
        assertTrue(AiError.RateLimited(p).allowsFallback())
        assertTrue(AiError.ServerError(p, 500).allowsFallback())
        assertFalse(AiError.NoConnection.allowsFallback())
        assertFalse(AiError.NotConfigured(p).allowsFallback())
        assertFalse(AiError.Unauthorized(p).allowsFallback())
        assertFalse(AiError.BadRequest(p, null).allowsFallback())
        assertFalse(AiError.InvalidResponse(p).allowsFallback())
        assertFalse(AiError.Unknown(null).allowsFallback())
    }

    @Test
    fun configuredProvidersListsOnlyProvidersWithKeys() {
        val r = router(keys = mapOf(AiProviderId.GEMINI.secretKey to "g-key"))
        assertEquals(setOf(AiProviderId.GEMINI), runBlocking { r.configuredProviders() })
    }

    @Test
    fun testModelSendsARealRequestWithTheChosenModel() {
        val settings = AiSettings(models = mapOf(AiProviderId.OPENAI to "probe-model"))
        val result = runBlocking { router(settings).testModel(AiProviderId.OPENAI) }
        assertTrue(result is AiResult.Success)
        assertEquals("probe-model", openAi.lastRequest?.model)
        assertTrue(openAi.lastRequest!!.messages.single().content.contains("OK"))
        assertNull(openAi.lastRequest?.systemPrompt)
    }

    @Test
    fun testConnectionNeedsAKey() {
        val result = runBlocking { router(keys = emptyMap()).testConnection(AiProviderId.OPENAI) }
        assertEquals(
            AiError.NotConfigured(AiProviderId.OPENAI),
            (result as AiResult.Failure).error
        )
    }
}
