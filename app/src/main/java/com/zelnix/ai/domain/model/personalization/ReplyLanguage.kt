package com.zelnix.ai.domain.model.personalization

/** A language the assistant can be asked to write in. This is the written language, separate from the spoken one. */
enum class ReplyLanguage(val label: String, val promptName: String, val instruction: String) {
    ENGLISH("English", "English", "Reply in English."),
    HINDI("Hindi (Devanagari)", "Hindi", "Reply in Hindi, written in Devanagari script."),
    HINGLISH(
        "Hinglish (Roman letters)", "Hinglish",
        "Reply in Hinglish: Hindi written in the Roman alphabet, mixed naturally with English words."
    );

    companion object {
        fun fromName(name: String?): ReplyLanguage? = entries.firstOrNull { it.name == name }
    }
}
