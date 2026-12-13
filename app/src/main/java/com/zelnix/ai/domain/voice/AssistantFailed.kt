package com.zelnix.ai.domain.voice

/**
 * The assistant (AI provider or chat storage) failed during a voice turn.
 * [detail] is safe to show and never contains an API key.
 */
data class AssistantFailed(val detail: String, val canRetry: Boolean) : VoiceError(detail, canRetry)
