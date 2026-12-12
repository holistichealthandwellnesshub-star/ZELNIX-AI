package com.zelnix.ai.domain.ai

import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiSettings
import com.zelnix.ai.testing.FakeAiClient
import com.zelnix.ai.testing.FakeSecretStore
import com.zelnix.ai.testing.FakeSettingsRepository
import com.zelnix.ai.testing.okResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiStatusReaderTest {

    private fun reader(settings: AiSettings, keys: Map<String, String>): AiStatusReader {
        val repo = FakeSettingsRepository(settings)
        val router = AiRouter(
            listOf(
                FakeAiClient(AiProviderId.OPENAI, okResponse("x", AiProviderId.OPENAI)),
                FakeAiClient(AiProviderId.GEMINI, okResponse("x", AiProviderId.GEMINI))
            ),
            FakeSecretStore(keys),
            repo,
            Dispatchers.Unconfined
        )
        return AiStatusReader(router, repo)
    }

    @Test
    fun noKeyMeansHasKeyFalse() {
        val status = runBlocking { reader(AiSettings(), emptyMap()).read() }
        assertNotNull(status)
        assertFalse(status!!.hasKey)
        assertEquals("OpenAI", status.providerName)
        assertEquals(AiProviderId.OPENAI.suggestedModel, status.model)
    }

    @Test
    fun onlyTheSelectedProvidersKeyCounts() {
        val keys = mapOf(AiProviderId.OPENAI.secretKey to "sk-test")
        val status = runBlocking {
            reader(AiSettings(selectedProvider = AiProviderId.GEMINI), keys).read()
        }
        assertFalse(status!!.hasKey)
    }

    @Test
    fun savedKeyAndCustomModelAreReported() {
        val keys = mapOf(AiProviderId.GEMINI.secretKey to "g-key")
        val settings = AiSettings(
            selectedProvider = AiProviderId.GEMINI,
            models = mapOf(AiProviderId.GEMINI to "gem-custom")
        )
        val status = runBlocking { reader(settings, keys).read() }!!
        assertTrue(status.hasKey)
        assertEquals("Google Gemini", status.providerName)
        assertEquals("gem-custom", status.model)
    }
}
