package com.zelnix.ai.domain.automation

import com.zelnix.ai.domain.memory.MemoryRules

enum class ParamType { TEXT, INTEGER, BOOLEAN, CHOICE }

internal val NAME_PATTERN = Regex("[a-z][a-z0-9_]*")

/** One input of an action. [min] and [max] apply to INTEGER, [maxLength] to TEXT, [choices] to CHOICE. */
data class ParamSpec(
    val name: String,
    val label: String,
    val type: ParamType = ParamType.TEXT,
    val required: Boolean = true,
    val maxLength: Int = 100,
    val choices: List<String> = emptyList(),
    val min: Int? = null,
    val max: Int? = null
) {
    init {
        require(NAME_PATTERN.matches(name)) { "Bad parameter name: $name" }
        require(label.isNotBlank()) { "Parameter $name needs a label" }
        require(maxLength > 0) { "maxLength must be positive" }
        if (type == ParamType.CHOICE) require(choices.isNotEmpty()) { "Parameter $name needs choices" }
        if (min != null && max != null) require(min <= max) { "min must not exceed max" }
    }
}

sealed interface ValidationResult {
    /** [params] holds only the values that were given, cleaned, under their parameter names. */
    data class Valid(val params: Map<String, String>) : ValidationResult

    /** Every message is safe to show and never repeats what the user typed. */
    data class Invalid(val errors: List<String>) : ValidationResult
}

object ParamValidator {
    private val yes = setOf("true", "yes", "on", "1")
    private val no = setOf("false", "no", "off", "0")

    fun validate(specs: List<ParamSpec>, raw: Map<String, String>): ValidationResult {
        val errors = ArrayList<String>()
        val known = specs.map { it.name }.toSet()
        raw.keys.filter { it !in known }.sorted().forEach { errors.add("Unexpected value: $it.") }

        val out = LinkedHashMap<String, String>()
        for (spec in specs) {
            val value = MemoryRules.flatten(raw[spec.name].orEmpty())
            if (value.isEmpty()) {
                if (spec.required) errors.add("${spec.label} is required.")
                continue
            }
            when (spec.type) {
                ParamType.TEXT ->
                    if (value.length > spec.maxLength) {
                        errors.add("${spec.label} is too long (at most ${spec.maxLength} characters).")
                    } else {
                        out[spec.name] = value
                    }

                ParamType.INTEGER -> {
                    val number = value.toIntOrNull()
                    val low = spec.min
                    val high = spec.max
                    when {
                        number == null -> errors.add("${spec.label} must be a whole number.")
                        low != null && number < low -> errors.add("${spec.label} must be at least $low.")
                        high != null && number > high -> errors.add("${spec.label} must be at most $high.")
                        else -> out[spec.name] = number.toString()
                    }
                }

                ParamType.BOOLEAN -> when (value.lowercase()) {
                    in yes -> out[spec.name] = "true"
                    in no -> out[spec.name] = "false"
                    else -> errors.add("${spec.label} must be yes or no.")
                }

                ParamType.CHOICE -> {
                    val match = spec.choices.firstOrNull { it.equals(value, ignoreCase = true) }
                    if (match == null) {
                        errors.add("${spec.label} must be one of: ${spec.choices.joinToString(", ")}.")
                    } else {
                        out[spec.name] = match
                    }
                }
            }
        }
        return if (errors.isEmpty()) ValidationResult.Valid(out) else ValidationResult.Invalid(errors)
    }
}
