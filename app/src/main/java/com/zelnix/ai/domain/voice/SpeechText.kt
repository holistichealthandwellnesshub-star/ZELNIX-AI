package com.zelnix.ai.domain.voice

/**
 * Turns a written reply into text that sounds right when spoken: no markdown symbols, URLs or
 * code. Long text is shortened and the user is told the rest is on screen.
 */
object SpeechText {
    const val DEFAULT_MAX_CHARS = 1500
    const val CODE_NOTICE = "The code is shown on screen."
    const val TRUNCATION_NOTICE = "The rest is on screen."

    private val codeBlock = Regex("```[\\s\\S]*?(?:```|\\z)")
    private val inlineCode = Regex("`([^`]*)`")
    private val link = Regex("\\[([^\\]]*)]\\([^)]*\\)")
    private val bareUrl = Regex("https?://\\S+")
    private val leader = Regex("^\\s{0,3}(?:#{1,6}|>)\\s*")
    private val bullet = Regex("^\\s*(?:[-*+•]|\\d+[.)])\\s+")
    private val markers = Regex("[*~]+")
    private val edgeUnderscores = Regex("(?<![\\p{L}\\p{N}])_+|_+(?![\\p{L}\\p{N}])")
    private val whitespace = Regex("\\s+")
    private val sentenceEnders = setOf('.', '!', '?', '।', '…')
    private val lineEnders = sentenceEnders + setOf(':', ';')

    fun forSpeech(text: String, maxChars: Int = DEFAULT_MAX_CHARS): String =
        truncate(clean(text), maxChars)

    fun clean(text: String): String {
        var noticed = false
        var s = codeBlock.replace(text) {
            if (noticed) {
                " "
            } else {
                noticed = true
                " $CODE_NOTICE "
            }
        }
        s = inlineCode.replace(s, "$1")
        s = link.replace(s, "$1")
        s = bareUrl.replace(s, " link ")

        val lines = s.lines()
            .map { bullet.replace(leader.replace(it, ""), "").trim() }
            .filter { line -> line.any { it.isLetterOrDigit() } }
            .map { if (it.last() in lineEnders) it else "$it." }

        s = lines.joinToString(" ")
        s = markers.replace(s, "")
        s = edgeUnderscores.replace(s, "")
        return whitespace.replace(s, " ").trim()
    }

    /** Cuts at a sentence end when possible and adds [TRUNCATION_NOTICE]. [maxChars] must be at least 50. */
    fun truncate(text: String, maxChars: Int): String {
        require(maxChars >= 50) { "maxChars must be at least 50" }
        if (text.length <= maxChars) return text
        val window = text.substring(0, maxChars)
        var cut = window.indexOfLast { it in sentenceEnders } + 1
        if (cut < maxChars / 2) cut = window.lastIndexOf(' ')
        if (cut <= 0) {
            cut = maxChars
            if (window[cut - 1].isHighSurrogate()) cut -= 1
        }
        return window.substring(0, cut).trimEnd() + " " + TRUNCATION_NOTICE
    }
}
