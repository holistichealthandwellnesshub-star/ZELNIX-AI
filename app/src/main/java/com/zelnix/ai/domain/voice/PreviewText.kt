package com.zelnix.ai.domain.voice

/** Sentences used by the voice preview. Hindi is used only when Hindi is the chosen language. */
object PreviewText {
    const val ENGLISH = "Hello, this is ZELNIX AI. This is how I sound."
    const val HINDI = "नमस्ते, मैं ZELNIX AI हूँ। मेरी आवाज़ ऐसी सुनाई देती है।"

    fun forLanguage(language: VoiceLanguage): String =
        if (language == VoiceLanguage.HINDI) HINDI else ENGLISH
}
