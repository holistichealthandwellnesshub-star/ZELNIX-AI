package com.zelnix.ai.domain.automation

import com.zelnix.ai.domain.voice.WakePhrases

/**
 * Matches typed text against the command templates of the actions. It is rule-based, not AI: it
 * knows only the phrases the actions list as triggers. A template with more fixed words wins,
 * so "open settings" beats "open {app}". Two different actions at the same strength are ambiguous.
 */
class CommandRecognizer(specs: List<ActionSpec>) {

    sealed interface Recognition {
        /** [params] are raw captured text. They still go through the engine's validation. */
        data class Match(val actionId: String, val params: Map<String, String>) : Recognition
        data class Ambiguous(val actionIds: List<String>) : Recognition
        data object NoMatch : Recognition
    }

    private class Entry(val actionId: String, val template: CompiledTemplate)

    private class Hit(val entry: Entry, val params: Map<String, String>)

    private val entries: List<Entry> = specs.flatMap { spec ->
        spec.triggers.map { Entry(spec.id, CommandTemplates.compile(it)) }
    }

    fun recognize(text: String): Recognition {
        val normalized = stripFiller(WakePhrases.normalize(text))
        if (normalized.isEmpty()) return Recognition.NoMatch

        val hits = entries.mapNotNull { entry ->
            entry.template.match(normalized)?.let { Hit(entry, it) }
        }
        if (hits.isEmpty()) return Recognition.NoMatch

        val strongest = hits.maxOf { it.entry.template.literalCount }
        val top = hits.filter { it.entry.template.literalCount == strongest }
        val ids = top.map { it.entry.actionId }.distinct()
        return if (ids.size == 1) {
            Recognition.Match(ids.first(), top.first().params)
        } else {
            Recognition.Ambiguous(ids)
        }
    }

    /** Removes polite openers and a closing "please", so "can you please open maps" means "open maps". */
    private fun stripFiller(text: String): String {
        var tokens = text.split(' ').filter { it.isNotEmpty() }
        var changed = true
        while (changed) {
            changed = false
            for (phrase in LEADING) {
                if (tokens.size > phrase.size && tokens.take(phrase.size) == phrase) {
                    tokens = tokens.drop(phrase.size)
                    changed = true
                    break
                }
            }
        }
        if (tokens.size > 1 && tokens.last() == "please") tokens = tokens.dropLast(1)
        return tokens.joinToString(" ")
    }

    private companion object {
        val LEADING: List<List<String>> = listOf(
            listOf("can", "you"), listOf("could", "you"), listOf("will", "you"),
            listOf("hey", "zelnix"), listOf("zelnix"), listOf("please"), listOf("kindly")
        )
    }
}
