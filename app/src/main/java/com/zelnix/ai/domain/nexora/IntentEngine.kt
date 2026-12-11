package com.zelnix.ai.domain.nexora

/**
 * Rule-based intent detection: counts whole-word keyword matches. It is not AI and knows
 * very little Hindi or Hinglish, so those messages mostly become [NexoraIntent.GENERAL].
 * On equal scores the earlier intent in [priority] wins.
 */
class IntentEngine {

    private val priority = listOf(
        NexoraIntent.CODING,
        NexoraIntent.STUDY,
        NexoraIntent.WRITING,
        NexoraIntent.PLANNING
    )

    private val rules: Map<NexoraIntent, List<Regex>> = mapOf(
        NexoraIntent.CODING to words(
            "code", "coding", "kotlin", "java", "python", "javascript", "html", "css", "bug",
            "debug", "compile", "compiler", "gradle", "android studio", "function",
            "stack trace", "exception", "error", "api", "sql", "script"
        ),
        NexoraIntent.STUDY to words(
            "homework", "physics", "chemistry", "biology", "math", "maths", "mathematics",
            "equation", "exam", "syllabus", "chapter", "derivative", "integral", "padhai"
        ),
        NexoraIntent.WRITING to words(
            "write", "draft", "rewrite", "email", "essay", "letter", "paraphrase",
            "proofread", "caption", "story", "poem"
        ),
        NexoraIntent.PLANNING to words(
            "plan", "schedule", "roadmap", "checklist", "timetable", "strategy",
            "organize", "organise", "goal", "goals"
        )
    )

    fun classify(text: String): NexoraIntent {
        if ("```" in text) return NexoraIntent.CODING
        val lower = text.lowercase()
        var best = NexoraIntent.GENERAL
        var bestScore = 0
        for (intent in priority) {
            val score = rules.getValue(intent).count { it.containsMatchIn(lower) }
            if (score > bestScore) {
                best = intent
                bestScore = score
            }
        }
        return best
    }

    private fun words(vararg phrases: String): List<Regex> = phrases.map {
        Regex("(?<![\\p{L}\\p{N}])${Regex.escape(it)}(?![\\p{L}\\p{N}])")
    }
}
