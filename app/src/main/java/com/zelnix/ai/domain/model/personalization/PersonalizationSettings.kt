package com.zelnix.ai.domain.model.personalization

/**
 * Everything the user can personalize, for one profile. Text fields hold cleaned single-line text.
 * [languageLocked] is only ever true when [preferredLanguage] is set.
 */
data class PersonalizationSettings(
    val personality: Personality = Personality.DEFAULT,
    val customCharacter: String = "",
    val answerMode: AnswerMode = AnswerMode.BALANCED,
    val formatStyle: FormatStyle = FormatStyle.DEFAULT,
    val userName: String = "",
    val customInstructions: String = "",
    val preferredLanguage: ReplyLanguage? = null,
    val languageLocked: Boolean = false
) {
    val isDefault: Boolean get() = this == PersonalizationSettings()
}
