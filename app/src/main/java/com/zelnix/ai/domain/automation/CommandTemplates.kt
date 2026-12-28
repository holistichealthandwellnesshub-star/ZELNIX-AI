package com.zelnix.ai.domain.automation

import com.zelnix.ai.domain.voice.WakePhrases

/** A command template such as "open {app}", compiled for matching. [literalCount] is the number of fixed words. */
class CompiledTemplate internal constructor(
    val template: String,
    private val regex: Regex,
    val paramNames: List<String>,
    val literalCount: Int
) {
    /** [normalizedText] must already be normalized with [WakePhrases.normalize]. Returns the captured values, or null. */
    fun match(normalizedText: String): Map<String, String>? {
        val found = regex.matchEntire(normalizedText) ?: return null
        val out = LinkedHashMap<String, String>()
        paramNames.forEachIndexed { index, name -> out[name] = found.groupValues[index + 1].trim() }
        return out
    }
}

/**
 * Templates are words and {placeholders}, for example "open {app}" or "{name} ko call karo".
 * A placeholder captures everything up to the next fixed word, or the rest of the text.
 */
object CommandTemplates {
    private val placeholder = Regex("\\{([a-z][a-z0-9_]*)\\}")

    fun compile(template: String): CompiledTemplate {
        val tokens = template.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        require(tokens.isNotEmpty()) { "Empty template" }

        val parts = ArrayList<String>()
        val names = ArrayList<String>()
        var literals = 0
        var previousWasPlaceholder = false

        for (token in tokens) {
            val holder = placeholder.matchEntire(token)
            if (holder != null) {
                require(!previousWasPlaceholder) { "Two placeholders in a row: $template" }
                val name = holder.groupValues[1]
                require(name !in names) { "Repeated placeholder: $name" }
                names.add(name)
                parts.add("(.+?)")
                previousWasPlaceholder = true
            } else {
                val words = WakePhrases.normalize(token)
                require(words.isNotEmpty()) { "Bad word in template: $token" }
                words.split(' ').forEach {
                    parts.add(Regex.escape(it))
                    literals++
                }
                previousWasPlaceholder = false
            }
        }
        require(literals > 0) { "A template needs at least one fixed word: $template" }
        return CompiledTemplate(
            template = template,
            regex = Regex("^" + parts.joinToString("\\s+") + "$"),
            paramNames = names,
            literalCount = literals
        )
    }
}
