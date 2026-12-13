package com.zelnix.ai.domain.voice

import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.domain.permission.PermissionChecker
import com.zelnix.ai.domain.repository.VoiceSettingsRepository
import com.zelnix.ai.domain.repository.WakeSettingsRepository
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first

sealed interface WakeResult {
    /** [command] is what was said after the phrase, and may be empty. */
    data class Detected(val phrase: String, val command: String) : WakeResult
    data class Failed(val error: VoiceError) : WakeResult
}

/** Both are needed before wake listening starts, so the microphone is never used invisibly. */
object WakeStartCheck {
    val required: List<AppPermission> = listOf(AppPermission.MICROPHONE, AppPermission.NOTIFICATIONS)

    fun missing(checker: PermissionChecker): List<AppPermission> =
        required.filterNot { checker.isGranted(it) }
}

/**
 * Listens in a loop until a wake phrase is heard. Each pass is one speech-recognition session, so
 * there are short gaps between sessions in which a phrase can be missed. Heard text that is not a
 * wake phrase is discarded and never stored or sent anywhere by this app.
 * Cancelling the coroutine stops the microphone.
 */
class WakeWordListener(
    private val stt: SpeechToText,
    private val voiceSettings: VoiceSettingsRepository,
    private val wakeSettings: WakeSettingsRepository,
    private val permissions: PermissionChecker,
    private val idleDelayMs: Long = DEFAULT_IDLE_DELAY_MS,
    private val maxConsecutiveFailures: Int = DEFAULT_MAX_FAILURES
) {
    suspend fun listenForWake(): WakeResult {
        var failures = 0
        while (true) {
            currentCoroutineContext().ensureActive()
            if (!permissions.isGranted(AppPermission.MICROPHONE)) {
                return WakeResult.Failed(VoiceError.PermissionDenied)
            }
            val language = voiceSettings.settings.first().language.tag
            val matcher = WakePhraseMatcher(wakeSettings.settings.first().activePhrases)

            when (val result = stt.listenOnce(language)) {
                is VoiceResult.Success -> {
                    failures = 0
                    matcher.match(result.value)?.let {
                        return WakeResult.Detected(it.phrase, it.command)
                    }
                    delay(idleDelayMs)
                }
                is VoiceResult.Failure -> {
                    val error = result.error
                    when {
                        error.isSilence() -> {
                            failures = 0
                            delay(idleDelayMs)
                        }
                        !error.retryable -> return WakeResult.Failed(error)
                        else -> {
                            failures++
                            if (failures >= maxConsecutiveFailures) return WakeResult.Failed(error)
                            delay(idleDelayMs * (1L shl failures.coerceAtMost(4)))
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val DEFAULT_IDLE_DELAY_MS = 500L
        const val DEFAULT_MAX_FAILURES = 5
    }
}
