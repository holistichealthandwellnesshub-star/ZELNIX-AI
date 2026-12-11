package com.zelnix.ai.domain.model.chat

/** Rules for chat titles, shared by creation and renaming. */
object ChatTitles {
    const val DEFAULT = "New chat"
    const val MAX_LENGTH = 60

    private val whitespace = Regex("\\s+")

    /** Collapses whitespace and shortens to [MAX_LENGTH]. Returns null if nothing is left. */
    fun clean(raw: String?): String? {
        val flat = raw?.replace(whitespace, " ")?.trim().orEmpty()
        if (flat.isEmpty()) return null
        var cut = flat.take(MAX_LENGTH)
        // Do not leave half of an emoji at the end.
        if (cut.length < flat.length && cut.last().isHighSurrogate()) cut = cut.dropLast(1)
        return cut.trimEnd().ifEmpty { null }
    }

    /** Title for a new chat, taken from its first message. */
    fun fromFirstMessage(text: String): String = clean(text) ?: DEFAULT
}
