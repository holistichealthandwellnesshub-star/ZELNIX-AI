package com.zelnix.ai.data.remote

import com.zelnix.ai.domain.model.ai.AiError
import com.zelnix.ai.domain.model.ai.AiProviderId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiErrorMapperTest {

    private val p = AiProviderId.OPENAI

    @Test
    fun authCodesMapToUnauthorized() {
        assertEquals(AiError.Unauthorized(p), AiErrorMapper.fromHttp(p, 401, null, "k"))
        assertEquals(AiError.Unauthorized(p), AiErrorMapper.fromHttp(p, 403, null, "k"))
    }

    @Test
    fun badApiKeyOn400MapsToUnauthorized() {
        val error = AiErrorMapper.fromHttp(
            AiProviderId.GEMINI, 400, "API key not valid. Please pass a valid API key.", "k"
        )
        assertEquals(AiError.Unauthorized(AiProviderId.GEMINI), error)
    }

    @Test
    fun unsupportedLocationIsNotReportedAsABadKey() {
        val error = AiErrorMapper.fromHttp(
            AiProviderId.GEMINI, 403, "User location is not supported for the API use.", "k"
        )
        assertTrue(error is AiError.BadRequest)
    }

    @Test
    fun rateLimitAndServerErrors() {
        assertEquals(AiError.RateLimited(p), AiErrorMapper.fromHttp(p, 429, null, "k"))
        assertEquals(AiError.ServerError(p, 503), AiErrorMapper.fromHttp(p, 503, null, "k"))
    }

    @Test
    fun otherCodesBecomeBadRequestWithDetail() {
        val error = AiErrorMapper.fromHttp(p, 404, "model not found", "k")
        assertEquals(AiError.BadRequest(p, "model not found"), error)
    }

    @Test
    fun blankDetailBecomesNull() {
        assertEquals(AiError.BadRequest(p, null), AiErrorMapper.fromHttp(p, 400, "   ", "k"))
    }

    @Test
    fun sanitizeRedactsKeyFlattensAndTruncates() {
        val text = AiErrorMapper.sanitize("bad sk-secret-1\nvalue sk-secret-1", "sk-secret-1")
        assertFalse(text.contains("sk-secret-1"))
        assertFalse(text.contains('\n'))
        assertTrue(text.contains("[redacted]"))
        assertEquals(300, AiErrorMapper.sanitize("x".repeat(1000), "k").length)
    }

    @Test
    fun apiKeyFormat() {
        assertTrue(ApiKeyFormat.isPlausible("sk-abc_123"))
        assertFalse(ApiKeyFormat.isPlausible(""))
        assertFalse(ApiKeyFormat.isPlausible("has space"))
        assertFalse(ApiKeyFormat.isPlausible("line\nbreak"))
        assertFalse(ApiKeyFormat.isPlausible("naïve"))
    }
}
