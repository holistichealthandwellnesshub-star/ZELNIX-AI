package com.zelnix.ai.testing

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.repository.VoiceSettingsRepository
import com.zelnix.ai.domain.voice.AudioFocusPort
import com.zelnix.ai.domain.voice.AudioPlayer
import com.zelnix.ai.domain.voice.CloudSpeechClient
import com.zelnix.ai.domain.voice.TextToSpeechPort
import com.zelnix.ai.domain.voice.VoiceLanguage
import com.zelnix.ai.domain.voice.VoiceProviderId
import com.zelnix.ai.domain.voice.VoiceResult
import com.zelnix.ai.domain.voice.VoiceSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeVoiceSettingsRepository(initial: VoiceSettings = VoiceSettings()) : VoiceSettingsRepository {
    private val state = MutableStateFlow(initial)
    override val settings: Flow<VoiceSettings> = state

    override suspend fun setLanguage(language: VoiceLanguage): DataResult<Unit> {
        state.value = state.value.copy(language = language)
        return DataResult.Ok(Unit)
    }

    override suspend fun setSpeechRate(rate: Float): DataResult<Unit> {
        state.value = state.value.copy(speechRate = rate)
        return DataResult.Ok(Unit)
    }

    override suspend fun setProvider(provider: VoiceProviderId): DataResult<Unit> {
        state.value = state.value.copy(provider = provider)
        return DataResult.Ok(Unit)
    }

    override suspend fun setCloudVoiceId(id: String): DataResult<Unit> {
        state.value = state.value.copy(cloudVoiceId = id)
        return DataResult.Ok(Unit)
    }

    override suspend fun setCloudModel(model: String): DataResult<Unit> {
        state.value = state.value.copy(cloudModel = model)
        return DataResult.Ok(Unit)
    }
}

class FakeCloudSpeech : CloudSpeechClient {
    data class Call(val key: String, val voiceId: String, val model: String, val text: String)

    val calls = mutableListOf<Call>()

    /** Receives the zero-based call index. */
    var handler: (Int) -> VoiceResult<ByteArray> = { VoiceResult.Success(byteArrayOf(1, 2, 3)) }

    override suspend fun synthesize(
        apiKey: String,
        voiceId: String,
        model: String,
        text: String
    ): VoiceResult<ByteArray> {
        calls.add(Call(apiKey, voiceId, model, text))
        return handler(calls.size - 1)
    }
}

class FakeAudioPlayer : AudioPlayer {
    val played = mutableListOf<ByteArray>()
    var stopCalls = 0

    /** Receives the zero-based index of the clip being played. */
    var handler: (Int) -> VoiceResult<Unit> = { VoiceResult.Success(Unit) }

    override suspend fun play(audio: ByteArray): VoiceResult<Unit> {
        played.add(audio)
        return handler(played.size - 1)
    }

    override fun stop() {
        stopCalls++
    }
}

class FakeTts : TextToSpeechPort {
    data class Spoken(val text: String, val languageTag: String?, val rate: Float)

    val spoken = mutableListOf<Spoken>()
    var result: VoiceResult<Unit> = VoiceResult.Success(Unit)
    var stopCalls = 0

    override suspend fun isAvailable(): Boolean = true

    override suspend fun speak(text: String, languageTag: String?, rate: Float): VoiceResult<Unit> {
        spoken.add(Spoken(text, languageTag, rate))
        return result
    }

    override fun stop() {
        stopCalls++
    }

    override fun shutdown() {}
}

class FakeAudioFocus : AudioFocusPort {
    var grant = true
    var acquired = 0
    var released = 0
    private var onLost: (() -> Unit)? = null

    override fun acquire(onLost: () -> Unit): Boolean {
        if (!grant) return false
        acquired++
        this.onLost = onLost
        return true
    }

    override fun release() {
        released++
    }

    /** Simulates another app taking audio focus. */
    fun lose() {
        onLost?.invoke()
    }
}
