package com.zelnix.ai.domain.voice

import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.testing.FakePermissionChecker
import com.zelnix.ai.testing.FakeSpeechToText
import com.zelnix.ai.testing.FakeVoiceSettingsRepository
import com.zelnix.ai.testing.FakeWakeSettingsRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WakeWordListenerTest {

    private val stt = FakeSpeechToText()
    private val permissions = FakePermissionChecker()

    private fun listener(
        voice: VoiceSettings = VoiceSettings(),
        wake: WakeSettings = WakeSettings(),
        maxFailures: Int = 3
    ) = WakeWordListener(
        stt = stt,
        voiceSettings = FakeVoiceSettingsRepository(voice),
        wakeSettings = FakeWakeSettingsRepository(wake),
        permissions = permissions,
        idleDelayMs = 500,
        maxConsecutiveFailures = maxFailures
    )

    private fun heard(text: String) = VoiceResult.Success(text)
    private fun failed(error: VoiceError) = VoiceResult.Failure(error)

    @Test
    fun detectsThePhraseAndTheCommand() = runTest {
        stt.script.add(heard("hey zelnix open maps"))
        assertEquals(WakeResult.Detected("hey zelnix", "open maps"), listener().listenForWake())
    }

    @Test
    fun keepsListeningPastOtherSpeechAndSilence() = runTest {
        stt.script.add(heard("good morning"))
        stt.script.add(failed(VoiceError.NoSpeech))
        stt.script.add(heard("zelnix on"))
        assertEquals(WakeResult.Detected("zelnix on", ""), listener().listenForWake())
        assertEquals(3, stt.listens)
    }

    @Test
    fun customPhrasesAreUsed() = runTest {
        stt.script.add(heard("Hello, computer! what time is it"))
        val result = listener(wake = WakeSettings(listOf("hello computer"))).listenForWake()
        assertEquals(WakeResult.Detected("hello computer", "what time is it"), result)
    }

    @Test
    fun theSpokenLanguageIsPassedToTheRecognizer() = runTest {
        stt.script.add(heard("hey zelnix"))
        listener(voice = VoiceSettings(language = VoiceLanguage.HINDI)).listenForWake()
        assertEquals(listOf<String?>("hi-IN"), stt.languages)
    }

    @Test
    fun missingMicrophonePermissionFailsWithoutListening() = runTest {
        permissions.granted = emptySet()
        assertEquals(WakeResult.Failed(VoiceError.PermissionDenied), listener().listenForWake())
        assertEquals(0, stt.listens)
    }

    @Test
    fun aNonRetryableErrorStopsImmediately() = runTest {
        stt.script.add(failed(VoiceError.RecognizerUnavailable))
        assertEquals(WakeResult.Failed(VoiceError.RecognizerUnavailable), listener().listenForWake())
        assertEquals(1, stt.listens)
    }

    @Test
    fun repeatedRetryableErrorsEventuallyGiveUp() = runTest {
        stt.defaultResult = failed(VoiceError.Busy)
        assertEquals(WakeResult.Failed(VoiceError.Busy), listener(maxFailures = 3).listenForWake())
        assertEquals(3, stt.listens)
    }

    @Test
    fun aSuccessfulListenResetsTheFailureCount() = runTest {
        stt.script.add(failed(VoiceError.Busy))
        stt.script.add(failed(VoiceError.Busy))
        stt.script.add(heard("just noise"))
        stt.script.add(failed(VoiceError.Busy))
        stt.script.add(failed(VoiceError.Busy))
        stt.script.add(heard("hey zelnix"))
        assertTrue(listener(maxFailures = 3).listenForWake() is WakeResult.Detected)
        assertEquals(6, stt.listens)
    }

    @Test
    fun wakeStartNeedsMicrophoneAndNotifications() {
        assertTrue(WakeStartCheck.missing(permissions).isEmpty())

        permissions.granted = setOf(AppPermission.MICROPHONE)
        assertEquals(listOf(AppPermission.NOTIFICATIONS), WakeStartCheck.missing(permissions))

        permissions.granted = emptySet()
        assertEquals(
            listOf(AppPermission.MICROPHONE, AppPermission.NOTIFICATIONS),
            WakeStartCheck.missing(permissions)
        )
    }
}
