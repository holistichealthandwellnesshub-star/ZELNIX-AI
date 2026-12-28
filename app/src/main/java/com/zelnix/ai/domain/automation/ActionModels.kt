package com.zelnix.ai.domain.automation

import com.zelnix.ai.domain.permission.AppPermission

enum class ActionCategory(val label: String) {
    APPS("Apps"),
    PHONE("Calls and contacts"),
    DEVICE("Device"),
    MESSAGING("Messaging"),
    REMINDERS("Reminders")
}

/** [ASK] shows what will happen and needs the user's approval. [NONE] is only for actions that change nothing outside the app. */
enum class ConfirmationLevel { NONE, ASK }

/**
 * Everything the engine needs to know about an action, without running it.
 * [triggers] are command templates for the recognizer, and [example] is one phrase shown in the UI.
 */
data class ActionSpec(
    val id: String,
    val title: String,
    val description: String,
    val category: ActionCategory,
    val params: List<ParamSpec> = emptyList(),
    val confirmation: ConfirmationLevel = ConfirmationLevel.ASK,
    val requiresAuthentication: Boolean = false,
    val permissions: List<AppPermission> = emptyList(),
    val triggers: List<String> = emptyList(),
    val example: String? = null
) {
    init {
        require(NAME_PATTERN.matches(id)) { "Bad action id: $id" }
        require(title.isNotBlank() && description.isNotBlank()) { "Action $id needs a title and description" }
        val names = params.map { it.name }
        require(names.toSet().size == names.size) { "Action $id has duplicate parameters" }
        triggers.forEach { trigger ->
            val compiled = CommandTemplates.compile(trigger)
            require(compiled.paramNames.all { it in names }) { "Trigger \"$trigger\" uses an unknown parameter" }
        }
        if (requiresAuthentication) {
            require(confirmation == ConfirmationLevel.ASK) {
                "Action $id needs authentication, so it must also ask for confirmation"
            }
        }
    }
}

sealed class ActionFailure(val userMessage: String) {
    data class NotFound(val what: String) : ActionFailure("I could not find $what.")

    data class Ambiguous(val options: List<String>) : ActionFailure(
        "More than one match: ${options.take(5).joinToString(", ")}. Be more specific."
    )

    /** Something the phone or the situation does not allow, with a reason safe to show. */
    data class Unavailable(val reason: String) : ActionFailure(reason)

    data class Failed(val reason: String) : ActionFailure(reason)
}

sealed interface ActionResult {
    /** [message] should not contain phone numbers or other private details: it is stored in history. */
    data class Success(val message: String, val details: List<String> = emptyList()) : ActionResult

    data class Failure(val failure: ActionFailure) : ActionResult
}

/** An action the engine can run. Implementations never ask the user anything: the engine does. */
interface AutomationAction {
    val spec: ActionSpec

    /** Plain words for exactly what will happen, shown before the user approves. [params] are already validated. */
    fun describe(params: Map<String, String>): String

    /** Does the work. [params] are already validated, confirmed and, if needed, authenticated. */
    suspend fun execute(params: Map<String, String>): ActionResult
}

/** A validated request waiting for approval. Only the engine creates these, and each can run once. */
data class PreparedAction(
    val id: Long,
    val spec: ActionSpec,
    val params: Map<String, String>,
    val description: String
)
