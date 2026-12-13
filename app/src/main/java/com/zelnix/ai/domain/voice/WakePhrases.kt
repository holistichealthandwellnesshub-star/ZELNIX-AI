package com.zelnix.ai.domain.voice

/** Built-in wake phrases and the rules for custom ones. */
object WakePhrases {
    val DEFAULTS: List<String> = listOf("hey zelnix", "zelnix on")
    const val MAX_CUSTOM = 5
    const val MIN_CHARS = 4
    const val MAX_CHARS = 40
    const val MAX_WORDS = 5

    /**
     * Lowercases, drops apostrophes ("what's" becomes "whats"), turns every other symbol into a
     * single space, and keeps letters, digits and combining marks (so Hindi vowel signs survive).
     */
    fun normalize(text: String): String {
        val out = StringBuilder(text.length)
        var lastWasSpace = true
        for (c in text.lowercase()) {
            when {
                c == '\'' || c == '’' -> Unit
                isWordChar(c) -> {
                    out.append(c)
                    lastWasSpace = false
                }
                !lastWasSpace -> {
                    out.append(' ')
                    lastWasSpace = true
                }
            }
        }
        return out.toString().trimEnd()
    }

    /** Returns the normalized phrase if it is acceptable as a custom wake phrase, else null. */
    fun validateCustom(raw: String): String? {
        val phrase = normalize(raw)
        if (phrase.length !in MIN_CHARS..MAX_CHARS) return null
        if (phrase.split(' ').size > MAX_WORDS) return null
        if (phrase.none { it.isLetter() }) return null
        return phrase
    }

    private fun isWordChar(c: Char): Boolean {
        if (c.isLetterOrDigit()) return true
        val type = Character.getType(c)
        return type == Character.NON_SPACING_MARK.toInt() ||
            type == Character.COMBINING_SPACING_MARK.toInt()
    }
}

data class WakeMatch(val phrase: String, val command: String)

/**
 * Finds a wake phrase inside a recognised sentence. Matching ignores spaces, so "hey zel nix"
 * matches "hey zelnix", and allows one wrong letter for phrases of 8 or more letters.
 * [WakeMatch.command] is what was said after the phrase, normalized and possibly empty.
 */
class WakePhraseMatcher(phrases: List<String>) {

    private class Target(val phrase: String, val wordCount: Int, val compact: String, val maxDistance: Int)

    private class Candidate(val phrase: String, val start: Int, val end: Int)

    private val targets: List<Target> = phrases
        .map { WakePhrases.normalize(it) }
        .filter { it.isNotEmpty() }
        .distinct()
        .map {
            val compact = it.replace(" ", "")
            Target(it, it.split(' ').size, compact, if (compact.length >= FUZZY_MIN_LENGTH) 1 else 0)
        }

    fun match(utterance: String): WakeMatch? {
        val tokens = WakePhrases.normalize(utterance).split(' ').filter { it.isNotEmpty() }
        if (tokens.isEmpty() || targets.isEmpty()) return null

        var best: Candidate? = null
        for (target in targets) {
            val found = find(tokens, target) ?: continue
            if (best == null || found.start < best.start ||
                (found.start == best.start && found.end > best.end)
            ) {
                best = found
            }
        }
        val chosen = best ?: return null
        return WakeMatch(chosen.phrase, tokens.drop(chosen.end).joinToString(" "))
    }

    private fun find(tokens: List<String>, target: Target): Candidate? {
        for (start in tokens.indices) {
            var joined = ""
            val longest = minOf(target.wordCount + 2, tokens.size - start)
            for (length in 1..longest) {
                joined += tokens[start + length - 1]
                if (joined.length > target.compact.length + target.maxDistance) break
                if (withinEditDistance(joined, target.compact, target.maxDistance)) {
                    return Candidate(target.phrase, start, start + length)
                }
            }
        }
        return null
    }

    private companion object {
        const val FUZZY_MIN_LENGTH = 8
    }
}

/** True if [a] can become [b] with at most [max] single-letter edits. */
internal fun withinEditDistance(a: String, b: String, max: Int): Boolean {
    if (a == b) return true
    if (max == 0) return false
    if (kotlin.math.abs(a.length - b.length) > max) return false
    var previous = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        val current = IntArray(b.length + 1)
        current[0] = i
        for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            current[j] = minOf(previous[j] + 1, current[j - 1] + 1, previous[j - 1] + cost)
        }
        previous = current
    }
    return previous[b.length] <= max
}
