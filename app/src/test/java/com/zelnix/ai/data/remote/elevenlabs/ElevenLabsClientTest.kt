package com.zelnix.ai.data.remote.elevenlabs

import com.zelnix.ai.data.remote.NetworkFactory
import com.zelnix.ai.domain.voice.VoiceError
import com.zelnix.ai.domain.voice.VoiceResult
import java.io.ByteArrayInputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ElevenLabsClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: ElevenLabsClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = ElevenLabsClient(baseUrl = server.url("/").toString())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun enqueue(code: Int, body: String) {
        server.enqueue(MockResponse().setResponseCode(code).setBody(body))
    }

    private fun synth(
        key: String = "el-key",
        voice: String = "voice123",
        model: String = "model-x",
        text: String = "Hello"
    ) = runBlocking { client.synthesize(key, voice, model, text) }

    private fun errorOf(result: VoiceResult<*>): VoiceError = (result as VoiceResult.Failure).error

    @Test
    fun successSendsTheRightRequestAndReturnsTheAudioBytes() {
        enqueue(200, "abcd")
        val result = synth(text = "Hello world")

        assertArrayEquals("abcd".toByteArray(), (result as VoiceResult.Success).value)

        val recorded = server.takeRequest()
        assertEquals("/v1/text-to-speech/voice123?output_format=mp3_44100_128", recorded.path)
        assertEquals("el-key", recorded.getHeader("xi-api-key"))
        assertEquals("audio/mpeg", recorded.getHeader("Accept"))
        assertFalse(recorded.path!!.contains("el-key"))
        val sent = NetworkFactory.json.parseToJsonElement(recorded.body.readUtf8()).jsonObject
        assertEquals("Hello world", sent["text"]?.jsonPrimitive?.content)
        assertEquals("model-x", sent["model_id"]?.jsonPrimitive?.content)
    }

    @Test
    fun badKeyIs401Unauthorized() {
        enqueue(401, """{"detail":{"status":"invalid_api_key","message":"Invalid API key"}}""")
        assertEquals(VoiceError.CloudUnauthorized, errorOf(synth()))
    }

    @Test
    fun aQuotaMessageOn401IsReportedAsRateLimited() {
        enqueue(401, """{"detail":{"status":"quota_exceeded","message":"You have exceeded your quota."}}""")
        assertEquals(VoiceError.CloudRateLimited, errorOf(synth()))
    }

    @Test
    fun tooManyRequests() {
        enqueue(429, """{"detail":"Too many concurrent requests"}""")
        assertEquals(VoiceError.CloudRateLimited, errorOf(synth()))
    }

    @Test
    fun validationErrorWithAnArrayDetailIsRejectedWithoutDetail() {
        enqueue(422, """{"detail":[{"loc":["body","text"],"msg":"bad"}]}""")
        assertEquals(VoiceError.CloudRejected(null), errorOf(synth()))
    }

    @Test
    fun theKeyIsNeverLeakedInErrorText() {
        enqueue(400, """{"detail":{"message":"problem with el-secret-key here"}}""")
        val error = errorOf(synth(key = "el-secret-key"))
        assertTrue(error is VoiceError.CloudRejected)
        assertFalse(error.userMessage.contains("el-secret-key"))
        assertTrue(error.userMessage.contains("[redacted]"))
    }

    @Test
    fun serverError() {
        enqueue(503, "down")
        assertEquals(VoiceError.CloudServerError(503), errorOf(synth()))
    }

    @Test
    fun emptyAudioIsInvalid() {
        enqueue(200, "")
        assertEquals(VoiceError.CloudInvalidAudio, errorOf(synth()))
    }

    @Test
    fun blankKeyIsNotConfiguredAndMakesNoRequest() {
        assertEquals(VoiceError.CloudNotConfigured, errorOf(synth(key = "  ")))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun malformedKeyIsRejectedWithoutARequest() {
        assertEquals(VoiceError.CloudUnauthorized, errorOf(synth(key = "bad\nkey")))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun unsafeVoiceIdsAreRejectedWithoutARequest() {
        assertTrue(errorOf(synth(voice = "../admin")) is VoiceError.CloudRejected)
        assertTrue(errorOf(synth(voice = "a/b")) is VoiceError.CloudRejected)
        assertTrue(errorOf(synth(voice = "")) is VoiceError.CloudRejected)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun blankModelAndBlankTextMakeNoRequest() {
        assertTrue(errorOf(synth(model = " ")) is VoiceError.CloudRejected)
        assertEquals(VoiceError.NothingToSpeak, errorOf(synth(text = "  ")))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun unreachableServerIsNoConnection() {
        val dead = MockWebServer()
        dead.start()
        val url = dead.url("/").toString()
        dead.shutdown()
        val deadClient = ElevenLabsClient(baseUrl = url)
        val result = runBlocking { deadClient.synthesize("el-key", "voice123", "m", "Hi") }
        assertEquals(VoiceError.CloudNoConnection, errorOf(result))
    }

    @Test
    fun slowServerIsATimeout() {
        val fast = ElevenLabsClient(
            baseUrl = server.url("/").toString(),
            okHttpClient = OkHttpClient.Builder().readTimeout(300, TimeUnit.MILLISECONDS).build()
        )
        server.enqueue(MockResponse().apply { socketPolicy = SocketPolicy.NO_RESPONSE })
        val result = runBlocking { fast.synthesize("el-key", "voice123", "m", "Hi") }
        assertEquals(VoiceError.CloudTimeout, errorOf(result))
    }

    @Test
    fun errorDetailParsing() {
        assertEquals("plain", cloudErrorDetail("""{"detail":"plain"}"""))
        assertEquals("nested", cloudErrorDetail("""{"detail":{"message":"nested"}}"""))
        assertNull(cloudErrorDetail("""{"detail":[1,2]}"""))
        assertNull(cloudErrorDetail("not json"))
        assertNull(cloudErrorDetail(null))
        assertNull(cloudErrorDetail("   "))
    }

    @Test
    fun readBoundedStopsAtTheLimit() {
        val data = ByteArray(100) { it.toByte() }
        assertArrayEquals(data, readBounded(ByteArrayInputStream(data), 100))
        assertNull(readBounded(ByteArrayInputStream(data), 99))
        assertArrayEquals(ByteArray(0), readBounded(ByteArrayInputStream(ByteArray(0)), 10))
    }
}
