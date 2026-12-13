package com.zelnix.ai.testing

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.domain.permission.PermissionChecker
import com.zelnix.ai.domain.permission.PermissionStatus
import com.zelnix.ai.domain.repository.WakeSettingsRepository
import com.zelnix.ai.domain.voice.SpeechToText
import com.zelnix.ai.domain.voice.TextToSpeechPort
import com.zelnix.ai.domain.voice.VoiceError
import com.zelnix.ai.domain.voice.VoiceResult
import com.zelnix.ai.domain.voice.WakePhrases
import com.zelnix.ai.domain.voice.WakeSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Returns scripted results in order, then [defaultResult]. */
class FakeSpeechToText(var available: Boolean = true) : SpeechToText {
    val script = ArrayDeque<VoiceResult<String>>()
    var defaultResult: VoiceResult<String> = VoiceResult.Failure(VoiceError.NoSpeech)
    var listens = 0
    val languages = mutableListOf<String?>()
    var onListen: suspend () -> Unit = {}

    override fun isAvailable(): Boolean = available

    override suspend fun listenOnce(
        languageTag: String?,
        onPartial: (String) -> Unit
    ): VoiceResult<String> {
        listens++
        languages.add(languageTag)
        onListen()
        return if (script.isEmpty()) defaultResult else script.removeFirst()
    }
}

class FakePermissionChecker(
    var granted: Set<AppPermission> = AppPermission.entries.toSet()
) : PermissionChecker {
    override fun status(permission: AppPermission): PermissionStatus =
        if (permission in granted) PermissionStatus.GRANTED else PermissionStatus.NOT_GRANTED
}

/** A speaker whose behaviour is supplied by the test. */
class HookedTts(private val onSpeak: suspend (String) -> VoiceResult<Unit>) : TextToSpeechPort {
    val spoken = mutableListOf<String>()
    var stopCalls = 0

    override suspend fun isAvailable(): Boolean = true

    override suspend fun speak(text: String, languageTag: String?, rate: Float): VoiceResult<Unit> {
        spoken.add(text)
        return onSpeak(text)
    }

    override fun stop() {
        stopCalls++
    }

    override fun shutdown() {}
}

class FakeWakeSettingsRepository(initial: WakeSettings = WakeSettings()) : WakeSettingsRepository {
    private val state = MutableStateFlow(initial)
    override val settings: Flow<WakeSettings> = state

    override suspend fun addPhrase(raw: String): DataResult<Unit> {
        val phrase = WakePhrases.validateCustom(raw) ?: return DataResult.Failed("invalid")
        state.value = WakeSettings((state.value.customPhrases + phrase).distinct())
        return DataResult.Ok(Unit)
    }

    override suspend fun removePhrase(phrase: String): DataResult<Unit> {
        state.value = WakeSettings(state.value.customPhrases - WakePhrases.normalize(phrase))
        return DataResult.Ok(Unit)
    }
}
