package com.zelnix.ai.domain.model.personalization

/**
 * How the assistant sounds. [guidance] is added to the system prompt; DEFAULT adds nothing.
 * These are tones, not claims about who the assistant is.
 */
enum class Personality(val label: String, val summary: String, val guidance: String?) {
    DEFAULT("Default", "Balanced and helpful.", null),
    FRIENDLY(
        "Friendly", "Warm and encouraging, like a kind friend.",
        "Be warm, friendly and encouraging, like a kind friend. Keep it natural."
    ),
    PROFESSIONAL(
        "Professional", "Precise and courteous.",
        "Be professional, precise and courteous. Avoid slang and jokes."
    ),
    FUNNY(
        "Funny", "Light-hearted, with gentle humor.",
        "Be light-hearted and use gentle humor where it fits, but never at the cost of accuracy or " +
            "kindness. Do not joke about serious or sensitive topics."
    ),
    SERIOUS(
        "Serious", "Direct and focused.",
        "Be serious, direct and focused. No jokes or small talk."
    ),
    MOTIVATIONAL(
        "Motivational", "Upbeat, with realistic next steps.",
        "Be upbeat and motivating. Encourage the user and point to realistic next steps. " +
            "Do not make promises or exaggerate."
    ),
    JARVIS(
        "Jarvis-style", "Polished, courteous and dryly witty.",
        "Speak like a polished, courteous digital butler: calm, efficient and occasionally dryly " +
            "witty. Address the user respectfully. Do not claim to be any fictional character."
    ),
    CASUAL(
        "Casual", "Relaxed, like chatting with a friend.",
        "Be casual and relaxed, like chatting with a friend. Use short sentences and simple words."
    );

    companion object {
        fun fromName(name: String?): Personality? = entries.firstOrNull { it.name == name }
    }
}
