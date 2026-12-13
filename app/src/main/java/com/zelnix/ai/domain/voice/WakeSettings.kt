package com.zelnix.ai.domain.voice

/** Wake phrases the user added. The built-in phrases are always active and cannot be removed. */
data class WakeSettings(val customPhrases: List<String> = emptyList()) {
    val activePhrases: List<String> get() = (WakePhrases.DEFAULTS + customPhrases).distinct()
}
