package com.zelnix.ai.data.remote.openai

import com.zelnix.ai.data.remote.NetworkFactory
import com.zelnix.ai.domain.model.ai.AiError
import com.zelnix.ai.domain.model.ai.AiMessage
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiRequest
import com.zelnix.ai.domain.model.ai.AiResult
import com.zelnix.ai.domain.model.ai.AiRole
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OpenAiClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: OpenAiClient

    private val request = AiRequest(
        model = "gpt-test",
        messages = listOf(AiMessage(AiRole.USER, "Hello")),
        systemPrompt = "Be brief."
    )

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = OpenAiClient(baseUrl = server.url("/v1/").toString())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun enqueue(code: Int, body: String) {
        server.enqueue(MockResponse().setResponseCode(code).setBody(body))
    }

    private fun failure(result: AiResult<*>): AiError = (result as AiResult.Failure).error

    @Test
    fun generateSendsCorrectRequestAndReturnsRealText() {
        enqueue(200, """{"model":"gpt-test-1","choices":[{"message":{"content":"Hi there"}}]}""")

        val result = runBlocking { client.generate("sk-test", request) }

        val success = result as AiResult.Success
        assertEquals("Hi there", success.value.text)
        assertEquals(AiProviderId.OPENAI, success.value.provider)
        assertEquals("gpt-test-1", success.value.model)

        val recorded = server.takeRequest()
        assertEquals("/v1/chat/completions", recorded.path)
        assertEquals("Bearer sk-test", recorded.getHeader("Authorization"))
        val sent = NetworkFactory.json.parseToJsonElement(recorded.body.readUtf8()).jsonObject
        assertEquals("gpt-test", sent["model"]?.jsonPrimitive?.content)
        val messages = sent["messages"]!!.jsonArray
        assertEquals("system", messages[0].jsonObject["role"]?.jsonPrimitive?.content)
        assertEquals("user", messages[1].jsonObject["role"]?.jsonPrimitive?.content)
        assertFalse(sent.containsKey("temperature"))
    }

    @Test
    fun unauthorizedResponse() {
        enqueue(401, """{"error":{"message":"Incorrect API key provided: sk-te***st"}}""")
        val error = failure(runBlocking { client.generate("sk-test", request) })
        assertEquals(AiError.Unauthorized(AiProviderId.OPENAI), error)
        assertFalse(error.userMessage.contains("sk-te"))
    }

    @Test
    fun rateLimitResponse() {
        enqueue(429, """{"error":{"message":"You exceeded your current quota"}}""")
        assertEquals(
            AiError.RateLimited(AiProviderId.OPENAI),
            failure(runBlocking { client.generate("sk-test", request) })
        )
    }

    @Test
    fun serverErrorResponse() {
        enqueue(500, "oops")
        assertEquals(
            AiError.ServerError(AiProviderId.OPENAI, 500),
            failure(runBlocking { client.generate("sk-test", request) })
        )
    }

    @Test
    fun badRequestNeverLeaksTheKey() {
        enqueue(400, """{"error":{"message":"bad value for sk-secret-key-123 here"}}""")
        val error = failure(runBlocking { client.generate("sk-secret-key-123", request) })
        assertTrue(error is AiError.BadRequest)
        assertFalse(error.userMessage.contains("sk-secret-key-123"))
        assertTrue(error.userMessage.contains("[redacted]"))
    }

    @Test
    fun malformedSuccessBodyIsInvalidResponse() {
        enqueue(200, "this is not json")
        assertEquals(
            AiError.InvalidResponse(AiProviderId.OPENAI),
            failure(runBlocking { client.generate("sk-test", request) })
        )
    }

    @Test
    fun emptyChoicesIsInvalidResponse() {
        enqueue(200, """{"choices":[]}""")
        assertEquals(
            AiError.InvalidResponse(AiProviderId.OPENAI),
            failure(runBlocking { client.generate("sk-test", request) })
        )
    }

    @Test
    fun blankKeyIsNotConfiguredAndMakesNoRequest() {
        val error = failure(runBlocking { client.generate("   ", request) })
        assertEquals(AiError.NotConfigured(AiProviderId.OPENAI), error)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun malformedKeyIsRejectedWithoutARequest() {
        val error = failure(runBlocking { client.generate("sk-bad\nkey", request) })
        assertEquals(AiError.Unauthorized(AiProviderId.OPENAI), error)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun blankModelIsRejectedWithoutARequest() {
        val error = failure(runBlocking { client.generate("sk-test", request.copy(model = " ")) })
        assertTrue(error is AiError.BadRequest)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun listModelsFiltersToChatModelsAndSorts() {
        enqueue(
            200,
            """{"data":[{"id":"gpt-4o"},{"id":"text-embedding-3-small"},{"id":"whisper-1"},
               {"id":"o3-mini"},{"id":"gpt-4o-mini"}]}"""
        )
        val result = runBlocking { client.listModels("sk-test") }
        assertEquals(listOf("gpt-4o", "gpt-4o-mini", "o3-mini"), (result as AiResult.Success).value)
    }

    @Test
    fun listModelsFallsBackToAllWhenNothingLooksLikeChat() {
        enqueue(200, """{"data":[{"id":"whisper-1"},{"id":"text-embedding-3-small"}]}""")
        val result = runBlocking { client.listModels("sk-test") }
        assertEquals(
            listOf("text-embedding-3-small", "whisper-1"),
            (result as AiResult.Success).value
        )
    }

    @Test
    fun testConnectionSucceedsWhenModelsLoad() {
        enqueue(200, """{"data":[{"id":"gpt-4o"}]}""")
        assertTrue(runBlocking { client.testConnection("sk-test") } is AiResult.Success)
        assertEquals("/v1/models", server.takeRequest().path)
    }

    @Test
    fun testConnectionReportsBadKey() {
        enqueue(401, """{"error":{"message":"nope"}}""")
        assertEquals(
            AiError.Unauthorized(AiProviderId.OPENAI),
            failure(runBlocking { client.testConnection("sk-test") })
        )
    }

    @Test
    fun unreachableServerIsNoConnection() {
        val dead = MockWebServer()
        dead.start()
        val url = dead.url("/v1/").toString()
        dead.shutdown()
        val deadClient = OpenAiClient(baseUrl = url)
        assertEquals(AiError.NoConnection, failure(runBlocking { deadClient.generate("sk-test", request) }))
    }

    @Test
    fun slowServerIsTimeout() {
        val fast = OpenAiClient(
            baseUrl = server.url("/v1/").toString(),
            okHttpClient = OkHttpClient.Builder().readTimeout(300, TimeUnit.MILLISECONDS).build()
        )
        server.enqueue(MockResponse().apply { socketPolicy = SocketPolicy.NO_RESPONSE })
        assertEquals(AiError.Timeout, failure(runBlocking { fast.generate("sk-test", request) }))
    }

    @Test
    fun chatModelHeuristic() {
        assertTrue(OpenAiClient.looksLikeChatModel("gpt-4o"))
        assertTrue(OpenAiClient.looksLikeChatModel("o1-mini"))
        assertTrue(OpenAiClient.looksLikeChatModel("chatgpt-4o-latest"))
        assertFalse(OpenAiClient.looksLikeChatModel("gpt-4o-realtime-preview"))
        assertFalse(OpenAiClient.looksLikeChatModel("gpt-4o-audio-preview"))
        assertFalse(OpenAiClient.looksLikeChatModel("text-embedding-3-large"))
        assertFalse(OpenAiClient.looksLikeChatModel("dall-e-3"))
    }
}
