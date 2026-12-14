package com.zelnix.ai.domain.personalization

import com.zelnix.ai.domain.model.personalization.ReplyLanguage

/**
 * Decides which language instruction, if any, goes into the prompt.
 *
 * - Language Lock on: always the chosen language.
 * - Otherwise a clearly Hindi or Hinglish message gets a matching instruction, because the base
 *   prompt does not say which script to use. Clear English gets none (the base prompt already
 *   says to reply in the user's language).
 * - If the message is too short or unclear to tell, the preferred language is used, if one is set.
 */
object LanguagePolicy {

    fun instruction(preferred: ReplyLanguage?, locked: Boolean, detected: DetectedLanguage): String? {
        if (locked && preferred != null) return lockText(preferred)
        val target = when (detected) {
            DetectedLanguage.HINDI -> ReplyLanguage.HINDI
            DetectedLanguage.HINGLISH -> ReplyLanguage.HINGLISH
            DetectedLanguage.ENGLISH -> return null
            DetectedLanguage.UNKNOWN -> preferred ?: return null
        }
        return softText(target)
    }

    private fun lockText(language: ReplyLanguage): String =
        "Language lock is on: always reply in ${language.promptName}, even if the user writes in " +
            "another language. Switch language only for a part the user explicitly asks you to " +
            "translate, and explain it in ${language.promptName}. ${language.instruction}"

    private fun softText(language: ReplyLanguage): String =
        "${language.instruction} If the user asks for another language, use that instead."
}
