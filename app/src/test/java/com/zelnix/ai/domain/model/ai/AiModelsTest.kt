package com.zelnix.ai.domain.model.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiModelsTest {

    @Test
    fun providerLookupByName() {
        assertEquals(AiProviderId.OPENAI, AiProviderId.fromName("OPENAI"))
        assertEquals(AiProviderId.GEMINI, AiProviderId.fromName("GEMINI"))
        assertNull(AiProviderId.fromName("nope"))
        assertNull(AiProviderId.fromName(null))
    }

    @Test
    fun providerSecretKeysAreUniqueAndNamesAreNotBlank() {
        assertEquals(AiProviderId.entries.size, AiProviderId.entries.map { it.secretKey }.toSet().size)
        assertTrue(AiProviderId.entries.all { it.displayName.isNotBlank() && it.suggestedModel.isNotBlank() })
    }

    @Test
    fun errorRetryFlagsMakeSense() {
        assertTrue(AiError.NoConnection.retryable)
        assertTrue(AiError.Timeout.retryable)
        assertTrue(AiError.RateLimited(AiProviderId.OPENAI).retryable)
        assertTrue(AiError.ServerError(AiProviderId.GEMINI, 503).retryable)
        assertFalse(AiError.NotConfigured(AiProviderId.OPENAI).retryable)
        assertFalse(AiError.Unauthorized(AiProviderId.GEMINI).retryable)
        assertFalse(AiError.BadRequest(AiProviderId.OPENAI, null).retryable)
    }

    @Test
    fun errorMessagesNameTheProvider() {
        val message = AiError.NotConfigured(AiProviderId.GEMINI).userMessage
        assertTrue(message.contains("Google Gemini"))
        assertTrue(AiError.ServerError(AiProviderId.OPENAI, 500).userMessage.contains("500"))
    }

    @Test
    fun badRequestIncludesDetailWhenPresent() {
        assertTrue(AiError.BadRequest(AiProviderId.OPENAI, "model not found").userMessage.contains("model not found"))
        assertFalse(AiError.BadRequest(AiProviderId.OPENAI, null).userMessage.contains("null"))
    }
}
