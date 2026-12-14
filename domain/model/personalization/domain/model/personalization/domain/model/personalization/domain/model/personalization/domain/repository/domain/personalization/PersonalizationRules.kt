package com.zelnix.ai.domain.personalization

import com.zelnix.ai.domain.memory.MemoryRules
import com.zelnix.ai.domain.model.DataResult

/**
 * What the free-text settings may contain. These are sent to the AI provider with every
 * message, so they get the same one-line cleaning and secret check as saved notes.
 */
object PersonalizationRules {
    const val NAME_MAX = 40
    const val CHARACTER_MAX = 300
    const val INSTRUCTIONS_MAX = 500

    fun prepareName(raw: String): DataResult<String> = prepare(raw, NAME_MAX, "name")

    fun prepareCharacter(raw: String): DataResult<String> = prepare(raw, CHARACTER_MAX, "character description")

    fun prepareInstructions(raw: String): DataResult<String> = prepare(raw, INSTRUCTIONS_MAX, "instructions")

    /** Blank input is valid and means "clear this field": it returns an empty string. */
    private fun prepare(raw: String, max: Int, what: String): DataResult<String> {
        val flat = MemoryRules.flatten(raw)
        return when {
            flat.isEmpty() -> DataResult.Ok("")
            flat.length > max -> DataResult.Failed(
                "That $what is too long. Keep it under $max characters (it is ${flat.length})."
            )
            MemoryRules.looksSensitive(flat) -> DataResult.Failed(
                "That looks like a password, PIN or API key. These settings are sent to your AI " +
                    "provider with every message, so ZELNIX AI does not save it."
            )
            else -> DataResult.Ok(flat)
        }
    }
}
