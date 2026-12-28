package com.zelnix.ai.domain.automation

/** Whether the engine must authenticate the user for a sensitive action right now. */
sealed interface AuthPolicy {
    /** The user turned the requirement off in settings. */
    data object NotRequired : AuthPolicy

    /** Authentication is required and the phone can do it. */
    data object Available : AuthPolicy

    /** Authentication is required but cannot be done. The action must not run. [reason] is safe to show. */
    data class Unavailable(val reason: String) : AuthPolicy
}

sealed interface AuthResult {
    data object Success : AuthResult
    data object Cancelled : AuthResult
    data class Failed(val message: String) : AuthResult
}

/** Confirms that the user is present, for example with a fingerprint, face or screen lock. */
interface AuthPort {
    suspend fun policy(): AuthPolicy

    /** [reason] is shown to the user. Only called after [policy] returned [AuthPolicy.Available]. */
    suspend fun authenticate(reason: String): AuthResult
}

/** Always unavailable. Used until real authentication is set up, so sensitive actions are blocked, never allowed by accident. */
class UnavailableAuthPort(
    private val reason: String = DEFAULT_REASON
) : AuthPort {

    override suspend fun policy(): AuthPolicy = AuthPolicy.Unavailable(reason)

    override suspend fun authenticate(reason: String): AuthResult = AuthResult.Failed(this.reason)

    companion object {
        const val DEFAULT_REASON = "Authentication is not set up in this build yet, so this action is blocked."
    }
}
