package com.zelnix.ai.domain.model.personalization

/** What kind of answer the assistant gives. BALANCED adds nothing to the prompt. */
enum class AnswerMode(val label: String, val summary: String, val guidance: String?) {
    BALANCED("Balanced", "A sensible length and depth for each question.", null),
    DETAILED(
        "Detailed", "Thorough, with explanation and examples.",
        "Give thorough, well-organised answers with explanation and relevant examples."
    ),
    SHORT(
        "Short", "As brief as possible.",
        "Answer as briefly as possible, usually one to three sentences. Skip any preamble. " +
            "Add detail only if asked."
    ),
    STUDY(
        "Study", "Step by step, with a check question.",
        "Teach step by step in simple language. Explain the reasoning, give a small example, and " +
            "end with a quick question the user can try."
    ),
    TECHNICAL(
        "Technical", "Precise, with code and commands.",
        "Be precise and technical. Use correct terminology, state assumptions and versions, and " +
            "put code or commands in fenced blocks when relevant."
    ),
    CREATIVE(
        "Creative", "Imaginative and expressive.",
        "Be imaginative and expressive. Offer original ideas and vivid wording. When facts " +
            "matter, stay accurate and say what is invented."
    ),
    MISSION(
        "Mission", "Turns a request into a goal, steps and decisions.",
        "Treat the request as a goal. Reply with the goal in one line, an ordered list of steps, " +
            "what you assumed, and what the user must decide or confirm. This is a plan only: you " +
            "cannot carry out any step yourself."
    );

    companion object {
        fun fromName(name: String?): AnswerMode? = entries.firstOrNull { it.name == name }
    }
}

/** How replies are laid out. DEFAULT adds nothing to the prompt. */
enum class FormatStyle(val label: String, val summary: String, val guidance: String?) {
    DEFAULT("Default", "The assistant decides.", null),
    PLAIN_TEXT(
        "Plain text", "No markdown symbols. Good for voice.",
        "Reply in plain text: no markdown symbols, headings, tables or bullet characters. " +
            "Use ordinary sentences."
    ),
    STRUCTURED(
        "Structured", "Short headings and lists when helpful.",
        "Use short headings and bullet lists when they make the answer easier to scan."
    );

    companion object {
        fun fromName(name: String?): FormatStyle? = entries.firstOrNull { it.name == name }
    }
}
