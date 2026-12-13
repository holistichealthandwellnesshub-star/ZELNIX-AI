package com.zelnix.ai.domain.voice

import com.zelnix.ai.testing.FakeAudioFocus
import com.zelnix.ai.testing.FakeAudioPlayer
import com.zelnix.ai.testing.FakeCloudSpeech
import com.zelnix.ai.testing.FakeSecretStore
import com.zelnix.ai.testing.FakeTts
import com.zelnix.ai.testing.FakeVoiceSettingsRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechOutputTest {

    private val cloud = FakeCloudSpeech()
    private val player = FakeAudioPlayer()
    private val tts = FakeTts()
    private val focus = FakeAudioFocus()

    private val cloudSettings = VoiceSettings(
        provider = VoiceProviderId.ELEVENLABS,
        cloudVoiceId = "voice123",
        cloudModel = "model-x"
    )

    // Splits into exactly two chunks when the chunk size is 20.
    private val twoChunkText = "Hello there friend. How are you today?"

    private fun output(
        settings: VoiceSettings,
        keys: Map<String, String> = mapOf(VoiceSecrets.ELEVENLABS_KEY to "el-key"),
        chunkChars: Int = SpeechOutput.DEFAULT_CLOUD_CHUNK_CHARS
    ) = SpeechOutput(
        settings = FakeVoiceSettingsRepository(settings),
        secrets = FakeSecretStore(keys),
        cloud = cloud,
        player = player,
        tts = tts,
        focus = focus,
        ioDispatcher = Dispatchers.Unconfined,
        cloudChunkChars = chunkChars
    )

    private fun speak(out: SpeechOutput, text: String) = runBlocking { out.speak(text) }

    private fun errorOf(result: VoiceResult<*>): VoiceError = (result as VoiceResult.Failure).error

    @Test
    fun phoneVoiceUsesTheLanguageAndSpeed() {
        val settings = VoiceSettings(language = VoiceLanguage.HINDI, speechRate = 1.5f)
        val result = speak(output(settings), "  Namaste  ") as VoiceResult.Success

        assertEquals(VoiceProviderId.ANDROID_TTS, result.value.provider)
        assertFalse(result.value.usedFallback)
        assertEquals(listOf(FakeTts.Spoken("Namaste", "hi-IN", 1.5f)), tts.spoken)
        assertTrue(cloud.calls.isEmpty())
        assertEquals(1, focus.acquired)
        assertEquals(1, focus.released)
    }

    @Test
    fun blankTextSpeaksNothingAndTakesNoFocus() {
        assertEquals(VoiceError.NothingToSpeak, errorOf(speak(output(VoiceSettings()), "   ")))
        assertEquals(0, focus.acquired)
    }

    @Test
    fun deniedFocusSpeaksNothing() {
        focus.grant = false
        assertEquals(VoiceError.AudioFocusDenied, errorOf(speak(output(VoiceSettings()), "Hi")))
        assertTrue(tts.spoken.isEmpty())
    }

    @Test
    fun elevenLabsSpeaksEveryChunkWithTheStoredKeyAndNeverUsesThePhoneVoice() {
        val result = speak(output(cloudSettings, chunkChars = 20), twoChunkText) as VoiceResult.Success

        assertEquals(VoiceProviderId.ELEVENLABS, result.value.provider)
        assertFalse(result.value.usedFallback)
        assertEquals(2, cloud.calls.size)
        assertEquals(2, player.played.size)
        assertTrue(tts.spoken.isEmpty())
        assertEquals(FakeCloudSpeech.Call("el-key", "voice123", "model-x", "Hello there friend."), cloud.calls[0])
        assertEquals("How are you today?", cloud.calls[1].text)
        assertEquals(1, focus.released)
    }

    @Test
    fun ifTheFirstChunkFailsThePhoneVoiceSpeaksEverythingAndSaysWhy() {
        cloud.handler = { VoiceResult.Failure(VoiceError.CloudServerError(503)) }
        val result = speak(output(cloudSettings, chunkChars = 20), twoChunkText) as VoiceResult.Success

        assertEquals(VoiceProviderId.ANDROID_TTS, result.value.provider)
        assertEquals(VoiceProviderId.ELEVENLABS, result.value.fellBackFrom)
        assertEquals(VoiceError.CloudServerError(503), result.value.cloudError)
        assertTrue(player.played.isEmpty())
        assertEquals(1, cloud.calls.size)
        assertEquals(twoChunkText, tts.spoken.single().text)
    }

    @Test
    fun ifALaterChunkFailsOnlyTheUnspokenPartIsSpokenByThePhone() {
        cloud.handler = { index ->
            if (index == 0) VoiceResult.Success(byteArrayOf(1)) else VoiceResult.Failure(VoiceError.CloudTimeout)
        }
        val result = speak(output(cloudSettings, chunkChars = 20), twoChunkText) as VoiceResult.Success

        assertTrue(result.value.usedFallback)
        assertEquals(1, player.played.size)
        assertEquals("How are you today?", tts.spoken.single().text)
        assertEquals(VoiceError.CloudTimeout, result.value.cloudError)
    }

    @Test
    fun missingKeyFallsBackWithNotConfiguredAndMakesNoCloudCall() {
        val result = speak(output(cloudSettings, keys = emptyMap()), "Hi") as VoiceResult.Success
        assertEquals(VoiceError.CloudNotConfigured, result.value.cloudError)
        assertTrue(cloud.calls.isEmpty())
        assertEquals("Hi", tts.spoken.single().text)
    }

    @Test
    fun missingVoiceIdFallsBackToo() {
        val settings = cloudSettings.copy(cloudVoiceId = "")
        val result = speak(output(settings), "Hi") as VoiceResult.Success
        assertEquals(VoiceError.CloudNotConfigured, result.value.cloudError)
        assertTrue(cloud.calls.isEmpty())
    }

    @Test
    fun aPlaybackFailureFallsBackToThePhoneVoice() {
        player.handler = { VoiceResult.Failure(VoiceError.PlaybackFailed) }
        val result = speak(output(cloudSettings), "Hello there.") as VoiceResult.Success
        assertEquals(VoiceError.PlaybackFailed, result.value.cloudError)
        assertEquals("Hello there.", tts.spoken.single().text)
    }

    @Test
    fun ifThePhoneFallbackAlsoFailsThatFailureIsReturned() {
        cloud.handler = { VoiceResult.Failure(VoiceError.CloudUnauthorized) }
        tts.result = VoiceResult.Failure(VoiceError.TtsFailed)
        assertEquals(VoiceError.TtsFailed, errorOf(speak(output(cloudSettings), "Hi")))
        assertEquals(1, focus.released)
    }

    @Test
    fun aUserStopDuringPlaybackIsNotAFallback() {
        player.handler = { VoiceResult.Failure(VoiceError.Interrupted) }
        val result = speak(output(cloudSettings), "Hi")
        assertEquals(VoiceError.Interrupted, errorOf(result))
        assertTrue(tts.spoken.isEmpty())
        assertEquals(1, focus.released)
    }

    @Test
    fun stoppingBetweenChunksPreventsTheNextChunkFromPlaying() {
        var out: SpeechOutput? = null
        player.handler = {
            out!!.stop()
            VoiceResult.Success(Unit)
        }
        out = output(cloudSettings, chunkChars = 20)

        val result = speak(out, twoChunkText)
        assertEquals(VoiceError.Interrupted, errorOf(result))
        assertEquals(1, player.played.size)
        assertTrue(tts.spoken.isEmpty())
        assertEquals(1, tts.stopCalls)
        assertEquals(1, player.stopCalls)
    }

    @Test
    fun losingAudioFocusStopsSpeech() {
        player.handler = {
            focus.lose()
            VoiceResult.Success(Unit)
        }
        val result = speak(output(cloudSettings, chunkChars = 20), twoChunkText)
        assertEquals(VoiceError.Interrupted, errorOf(result))
        assertEquals(1, player.played.size)
        assertEquals(1, focus.released)
    }

    @Test
    fun anUnsupportedPhoneLanguageIsReportedNotHidden() {
        tts.result = VoiceResult.Failure(VoiceError.LanguageUnsupported("hi-IN"))
        val result = speak(output(VoiceSettings(language = VoiceLanguage.HINDI)), "नमस्ते")
        assertEquals(VoiceError.LanguageUnsupported("hi-IN"), errorOf(result))
    }

    @Test
    fun speedIsClampedBeforeReachingThePhoneVoice() {
        speak(output(VoiceSettings(speechRate = 9f)), "Hi")
        assertEquals(SpeechRates.MAX, tts.spoken.single().rate, 0f)
    }

    @Test
    fun concurrentSpeakCallsAreSerialized() = runBlocking {
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var active = 0
        var maxActive = 0
        var calls = 0
        val blockingTts = object : TextToSpeechPort {
            override suspend fun isAvailable(): Boolean = true

            override suspend fun speak(
                text: String,
                languageTag: String?,
                rate: Float
            ): VoiceResult<Unit> {
                active++
                maxActive = maxOf(maxActive, active)
                calls++
                if (calls == 1) {
                    entered.complete(Unit)
                    release.await()
                }
                active--
                return VoiceResult.Success(Unit)
            }

            override fun stop() = Unit
            override fun shutdown() = Unit
        }
        val out = SpeechOutput(
            settings = FakeVoiceSettingsRepository(VoiceSettings()),
            secrets = FakeSecretStore(emptyMap()),
            cloud = cloud,
            player = player,
            tts = blockingTts,
            focus = focus,
            ioDispatcher = Dispatchers.Unconfined
        )

        val first = async { out.speak("First") }
        entered.await()
        val second = async { out.speak("Second") }
        yield()
        assertEquals("The second request must wait for the first.", 1, calls)

        release.complete(Unit)
        assertTrue(first.await() is VoiceResult.Success)
        assertTrue(second.await() is VoiceResult.Success)
        assertEquals(2, calls)
        assertEquals("The shared TTS engine must never have overlapping utterances.", 1, maxActive)
        assertEquals(2, focus.acquired)
        assertEquals(2, focus.released)
    }
    @Test
    fun stopCancelsAnInFlightCloudSynthesisWithoutFallingBack() = runBlocking {
        val requestStarted = CompletableDeferred<Unit>()
        val blockingCloud = object : CloudSpeechClient {
            override suspend fun synthesize(
                apiKey: String,
                voiceId: String,
                model: String,
                text: String
            ): VoiceResult<ByteArray> {
                requestStarted.complete(Unit)
                awaitCancellation()
            }
        }
        val out = SpeechOutput(
            settings = FakeVoiceSettingsRepository(cloudSettings),
            secrets = FakeSecretStore(mapOf(VoiceSecrets.ELEVENLABS_KEY to "el-key")),
            cloud = blockingCloud,
            player = player,
            tts = tts,
            focus = focus,
            ioDispatcher = Dispatchers.Unconfined
        )

        val speaking = async { out.speak("Please stop this speech.") }
        requestStarted.await()
        out.stop()

        assertEquals(VoiceError.Interrupted, errorOf(withTimeout(2_000) { speaking.await() }))
        assertTrue(tts.spoken.isEmpty())
        assertEquals(1, focus.released)
    }

}
