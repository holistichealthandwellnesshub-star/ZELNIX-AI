package com.zelnix.ai.domain.memory

import com.zelnix.ai.domain.model.DataResult

/** What a note may contain. Shared by saving and editing. */
object MemoryRules {
    const val MAX_LENGTH = 300
    const val MAX_COUNT = 100

    // Heuristics, not guarantees. They aim to stop the obvious cases from being sent to an AI provider.
    private val keywordPattern =
        Regex("(?i)\\b(password|passcode|passphrase|pin|otp|cvv)\\b\\s*(is|was|=|:)")
    private val tokenPattern = Regex("[A-Za-z0-9_\\-./+=]{28,}")

    /** Cleans [raw] and checks it. Returns the text to store, or a message that is safe to show. */
    fun prepare(raw: String): DataResult<String> {
        val flat = flatten(raw)
        return when {
            flat.isEmpty() -> DataResult.Failed("Write something to remember.")
            flat.length > MAX_LENGTH -> DataResult.Failed(
                "That is too long. Keep a note under $MAX_LENGTH characters (it is ${flat.length})."
            )
            looksSensitive(flat) -> DataResult.Failed(
                "That looks like a password, PIN or API key. Notes are sent to your AI provider " +
                    "with every message, so ZELNIX AI does not save it."
            )
            else -> DataResult.Ok(flat)
        }
    }

    /** One line: every run of whitespace and control characters becomes a single space. */
    fun flatten(raw: String): String {
        val out = StringBuilder(raw.length)
        var lastWasSpace = true
        for (c in raw) {
            if (c.isWhitespace() || c.isISOControl()) {
                if (!lastWasSpace) {
                    out.append(' ')
                    lastWasSpace = true
                }
            } else {
                out.append(c)
                lastWasSpace = false
            }
        }
        return out.toString().trimEnd()
    }

    fun looksSensitive(text: String): Boolean {
        if (keywordPattern.containsMatchIn(text)) return true
        return tokenPattern.findAll(text).any { match ->
            val token = match.value
            token.any { it.isDigit() } && token.any { it.isLetter() }
        }
    }
}
