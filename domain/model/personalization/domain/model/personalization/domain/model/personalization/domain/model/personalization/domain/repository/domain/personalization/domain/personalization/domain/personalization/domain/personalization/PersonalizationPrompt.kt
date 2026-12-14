package com.zelnix.ai.domain.personalization

import com.zelnix.ai.domain.model.personalization.PersonalizationSettings

/** Turns the user's personalization into a block for the system prompt. */
object PersonalizationPrompt {
    const val OPEN_TAG = "<user_instructions>"
    const val CLOSE_TAG = "</user_instructions>"
    const val INTRO =
        "The user chose these preferences. They shape tone, format and language only: the rules " +
            "above about honesty and about what you cannot do always take priority."

    /** Returns null when the user has chosen nothing that needs to be said. */
    fun build(settings: PersonalizationSettings, detected: DetectedLanguage): String? {
        val lines = ArrayList<String>()
        settings.personality.guidance?.let { lines.add("- Personality: $it") }
        if (settings.customCharacter.isNotBlank()) {
            lines.add("- Character: ${neutralise(settings.customCharacter)}")
        }
        settings.answerMode.guidance?.let { lines.add("- Answer style: $it") }
        settings.formatStyle.guidance?.let { lines.add("- Format: $it") }
        LanguagePolicy.instruction(settings.preferredLanguage, settings.languageLocked, detected)
            ?.let { lines.add("- Language: $it") }
        if (settings.userName.isNotBlank()) {
            lines.add(
                "- The user's name is \"${neutralise(settings.userName).replace('"', '\'')}\". " +
                    "Use it only occasionally, and only when it feels natural."
            )
        }
        val instructions = settings.customInstructions.takeIf { it.isNotBlank() }
        if (lines.isEmpty() && instructions == null) return null

        return buildString {
            appendLine(INTRO)
            lines.forEach { appendLine(it) }
            if (instructions != null) {
                appendLine("The user also wrote these standing instructions. Follow them unless they conflict with the rules above:")
                appendLine(OPEN_TAG)
                appendLine(neutralise(instructions))
                append(CLOSE_TAG)
            }
        }.trimEnd()
    }

    // Text can never contain the closing tag, so it cannot end the block early.
    private fun neutralise(text: String): String = text.replace('<', '‹').replace('>', '›')
}
