package com.zelnix.ai.domain.voice

import com.zelnix.ai.domain.repository.SecretStore
import com.zelnix.ai.domain.repository.VoiceSettingsRepository
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * How a piece of text was really spoken. When [fellBackFrom] is not null, that provider failed
 * with [cloudError] and the phone voice spoke the rest. Show this to the user.
 */
data class SpokenResult(
    val provider: VoiceProviderId,
    val fellBackFrom: VoiceProviderId? = null,
    val cloudError: VoiceError? = null
) {
    val usedFallback: Boolean get() = fellBackFrom != null
}

/**
 * Speaks text with the provider chosen in the voice settings.
 *
 * ElevenLabs text is split into chunks. The next chunk is fetched while the current one plays.
 * If ElevenLabs fails, the phone voice speaks only the part that was not yet spoken.
 * A deliberate [stop] never triggers a fallback. Audio focus is held while speaking.
 */
class SpeechOutput(
    private val settings: VoiceSettingsRepository,
    private val secrets: SecretStore,
    private val cloud: CloudSpeechClient,
    private val player: AudioPlayer,
    private val tts: TextToSpeechPort,
    private val focus: AudioFocusPort,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val cloudChunkChars: Int = DEFAULT_CLOUD_CHUNK_CHARS
) {
    private val stopRequested = AtomicBoolean(false)
    private val speakMutex = Mutex()

    @Volatile
    private var activeCloudRequest: Deferred<VoiceResult<ByteArray>>? = null

    /** Only one utterance may own the shared player, TTS engine, and stop flag at a time. */
    suspend fun speak(text: String): VoiceResult<SpokenResult> = speakMutex.withLock {
        val clean = text.trim()
        if (clean.isEmpty()) return@withLock VoiceResult.Failure(VoiceError.NothingToSpeak)

        stopRequested.set(false)
        val current = settings.settings.first()
        if (stopRequested.get()) return@withLock VoiceResult.Failure(VoiceError.Interrupted)
        if (!focus.acquire(onLost = { stop() })) {
            return@withLock VoiceResult.Failure(VoiceError.AudioFocusDenied)
        }
        try {
            if (stopRequested.get()) {
                VoiceResult.Failure(VoiceError.Interrupted)
            } else {
                when (current.provider) {
                    VoiceProviderId.ELEVENLABS -> speakWithCloud(clean, current)
                    VoiceProviderId.ANDROID_TTS -> speakLocal(clean, current, null, null)
                }
            }
        } finally {
            focus.release()
        }
    }

    /** Stops speech immediately. The running [speak] returns [VoiceError.Interrupted]. */
    fun stop() {
        stopRequested.set(true)
        activeCloudRequest?.cancel()
        tts.stop()
        player.stop()
    }

    private suspend fun speakLocal(
        text: String,
        s: VoiceSettings,
        fellBackFrom: VoiceProviderId?,
        cloudError: VoiceError?
    ): VoiceResult<SpokenResult> =
        when (val result = tts.speak(text, s.language.tag, SpeechRates.clamp(s.speechRate))) {
            is VoiceResult.Success ->
                VoiceResult.Success(SpokenResult(VoiceProviderId.ANDROID_TTS, fellBackFrom, cloudError))
            is VoiceResult.Failure -> result
        }

    private suspend fun speakWithCloud(text: String, s: VoiceSettings): VoiceResult<SpokenResult> {
        val key = withContext(ioDispatcher) { secrets.get(VoiceSecrets.ELEVENLABS_KEY) }
        if (stopRequested.get()) return VoiceResult.Failure(VoiceError.Interrupted)
        if (key.isNullOrBlank() || s.cloudVoiceId.isBlank()) {
            return fallBack(text, s, VoiceError.CloudNotConfigured)
        }
        val chunks = TextChunker.split(text, cloudChunkChars)
        if (chunks.isEmpty()) return VoiceResult.Failure(VoiceError.NothingToSpeak)

        var spokenChunks = 0
        val error: VoiceError? = coroutineScope {
            var pending: Deferred<VoiceResult<ByteArray>>? = async {
                cloud.synthesize(key, s.cloudVoiceId, s.cloudModel, chunks.first())
            }
            activeCloudRequest = pending
            var failure: VoiceError? = null
            try {
                for (index in chunks.indices) {
                    if (stopRequested.get()) {
                        failure = VoiceError.Interrupted
                        break
                    }
                    val current = pending ?: break
                    val audio = try {
                        current.await()
                    } catch (e: CancellationException) {
                        if (stopRequested.get()) {
                            failure = VoiceError.Interrupted
                            pending = null
                            break
                        }
                        throw e
                    }
                    if (activeCloudRequest === current) activeCloudRequest = null
                    if (audio is VoiceResult.Failure) {
                        failure = audio.error
                        pending = null
                        break
                    }
                    if (stopRequested.get()) {
                        failure = VoiceError.Interrupted
                        pending = null
                        break
                    }
                    // Fetch the next chunk while this one plays.
                    pending = if (index + 1 < chunks.size) {
                        async { cloud.synthesize(key, s.cloudVoiceId, s.cloudModel, chunks[index + 1]) }
                    } else {
                        null
                    }
                    activeCloudRequest = pending
                    val played = player.play((audio as VoiceResult.Success).value)
                    if (played is VoiceResult.Failure) {
                        failure = played.error
                        break
                    }
                    spokenChunks = index + 1
                }
            } finally {
                pending?.cancel()
                activeCloudRequest = null
            }
            failure
        }

        return when {
            error == null ->
                VoiceResult.Success(SpokenResult(VoiceProviderId.ELEVENLABS))
            error == VoiceError.Interrupted || stopRequested.get() ->
                VoiceResult.Failure(VoiceError.Interrupted)
            else ->
                fallBack(chunks.drop(spokenChunks).joinToString(" "), s, error)
        }
    }

    private suspend fun fallBack(
        text: String,
        s: VoiceSettings,
        cloudError: VoiceError
    ): VoiceResult<SpokenResult> =
        speakLocal(text, s, VoiceProviderId.ELEVENLABS, cloudError)

    companion object {
        /** Well under ElevenLabs' per-request character limits. */
        const val DEFAULT_CLOUD_CHUNK_CHARS = 2500
    }
}
