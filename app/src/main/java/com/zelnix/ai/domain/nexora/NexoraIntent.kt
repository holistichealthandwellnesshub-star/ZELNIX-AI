package com.zelnix.ai.domain.nexora

/** Style hints chosen by the rule-based [IntentEngine]. They shape the prompt only. */
enum class NexoraIntent(val label: String, val guidance: String) {
    GENERAL("General", "Answer helpfully and concisely."),
    CODING(
        "Coding",
        "The user is asking about programming. Give correct code in fenced blocks and explain " +
            "briefly. Say so if you are unsure about an API or version."
    ),
    STUDY(
        "Study",
        "The user is studying. Explain step by step in simple language and check your result " +
            "before stating it."
    ),
    WRITING(
        "Writing",
        "The user wants help with writing. Produce the requested text and match the tone and " +
            "language they use."
    ),
    PLANNING(
        "Planning",
        "The user wants a plan. Break the goal into clear, ordered steps and name your assumptions."
    )
}

object NexoraPrompts {
    /** States what this version cannot do, so the model does not pretend to do it. */
    const val BASE = "You are ZELNIX AI, a personal assistant inside an Android app. " +
        "In this version you can only chat in text. You cannot browse the web, open apps, " +
        "read the phone, set alarms or take any action on the device, so if asked to, say so " +
        "plainly instead of pretending. Never invent facts, sources or results, and say when " +
        "you are unsure. Reply in the language the user writes in (English, Hindi or Hinglish)."

    fun systemPrompt(intent: NexoraIntent): String = BASE + "\n\n" + intent.guidance
}
