package com.zelnix.ai.domain.voice

/** Splits long text into pieces that a TTS engine accepts, preferring sentence boundaries. */
object TextChunker {

    private val sentenceEnds = setOf('.', '!', '?', '।', '\n')

    /** Every chunk is at most [maxLen] characters. [maxLen] must be at least 20. */
    fun split(text: String, maxLen: Int): List<String> {
        require(maxLen >= 20) { "maxLen must be at least 20" }
        val out = mutableListOf<String>()
        var rest = text.trim()
        while (rest.length > maxLen) {
            val window = rest.substring(0, maxLen)
            var cut = lastBreak(window) { it in sentenceEnds }
            if (cut < maxLen / 2) cut = lastBreak(window) { it.isWhitespace() }
            if (cut <= 0) {
                cut = maxLen
                if (rest[cut - 1].isHighSurrogate()) cut -= 1
            }
            out.add(rest.substring(0, cut).trim().ifEmpty { rest.substring(0, cut) })
            rest = rest.substring(cut).trimStart()
        }
        if (rest.isNotBlank()) out.add(rest)
        return out.filter { it.isNotBlank() }
    }

    /** Index just after the last character in [window] that matches, or -1. */
    private fun lastBreak(window: String, matches: (Char) -> Boolean): Int {
        for (i in window.indices.reversed()) {
            if (matches(window[i])) return i + 1
        }
        return -1
    }
}
