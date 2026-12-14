package com.zelnix.ai.domain.automation

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.domain.permission.PermissionChecker
import com.zelnix.ai.domain.profile.ProfileManager
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface PrepareResult {
    /** [missingPermissions] are the permissions to request before running. They are checked again when running. */
    data class Ready(val action: PreparedAction, val missingPermissions: List<AppPermission>) : PrepareResult
    data class Invalid(val errors: List<String>) : PrepareResult
    data class Unknown(val actionId: String) : PrepareResult
    data object OwnerOnly : PrepareResult
}

sealed interface ExecuteResult {
    /** The action ran. [recorded] is false if history could not be written. */
    data class Executed(val result: ActionResult, val recorded: Boolean) : ExecuteResult

    /** Nothing ran. Ask the user, then call execute again with confirmed = true. */
    data object ConfirmationRequired : ExecuteResult

    data class PermissionsMissing(val missing: List<AppPermission>) : ExecuteResult

    data class AuthenticationUnavailable(val reason: String) : ExecuteResult

    /** The request stays valid, so the user can try again. */
    data class AuthenticationFailed(val message: String, val cancelled: Boolean) : ExecuteResult

    /** Unknown, already used, expired or altered request. Prepare it again. */
    data object NotPrepared : ExecuteResult

    data object OwnerOnly : ExecuteResult
}

/**
 * Runs actions in a fixed order that screens cannot skip:
 * prepare (validate) -> permissions -> confirmation -> authentication -> run once -> record.
 * Only the Owner can use it, checked again right before running.
 */
class AutomationEngine(
    private val registry: ActionRegistry,
    private val permissions: PermissionChecker,
    private val profiles: ProfileManager,
    private val auth: AuthPort,
    private val history: AutomationHistoryRepository,
    private val now: () -> Long = { System.currentTimeMillis() }
) {
    private class Pending(val action: PreparedAction, val createdAt: Long)

    private val lock = Mutex()
    private val pending = LinkedHashMap<Long, Pending>()
    private val counter = AtomicLong(0)

    suspend fun prepare(actionId: String, rawParams: Map<String, String>): PrepareResult {
        if (!isOwner()) return PrepareResult.OwnerOnly
        val action = registry.find(actionId) ?: return PrepareResult.Unknown(actionId)

        val params = when (val checked = ParamValidator.validate(action.spec.params, rawParams)) {
            is ValidationResult.Valid -> checked.params
            is ValidationResult.Invalid -> return PrepareResult.Invalid(checked.errors)
        }
        val prepared = PreparedAction(
            id = counter.incrementAndGet(),
            spec = action.spec,
            params = params,
            description = action.describe(params)
        )
        lock.withLock {
            dropExpired()
            pending[prepared.id] = Pending(prepared, now())
            while (pending.size > MAX_PENDING) pending.remove(pending.keys.first())
        }
        return PrepareResult.Ready(prepared, missingPermissions(prepared.spec))
    }

    suspend fun execute(prepared: PreparedAction, confirmed: Boolean): ExecuteResult {
        if (!isOwner()) {
            forget(prepared.id)
            return ExecuteResult.OwnerOnly
        }
        val action = registry.find(prepared.spec.id)
        val known = lock.withLock {
            dropExpired()
            pending[prepared.id]?.action
        }
        if (action == null || known == null || known != prepared) return ExecuteResult.NotPrepared

        val missing = missingPermissions(prepared.spec)
        if (missing.isNotEmpty()) return ExecuteResult.PermissionsMissing(missing)

        if (prepared.spec.confirmation == ConfirmationLevel.ASK && !confirmed) {
            return ExecuteResult.ConfirmationRequired
        }

        if (prepared.spec.requiresAuthentication) {
            when (val policy = auth.policy()) {
                AuthPolicy.NotRequired -> Unit
                is AuthPolicy.Unavailable -> {
                    record(prepared, AutomationOutcome.BLOCKED, policy.reason)
                    return ExecuteResult.AuthenticationUnavailable(policy.reason)
                }
                AuthPolicy.Available -> when (val result = auth.authenticate(prepared.description)) {
                    AuthResult.Success -> Unit
                    AuthResult.Cancelled -> {
                        record(prepared, AutomationOutcome.BLOCKED, CANCELLED_AUTH)
                        return ExecuteResult.AuthenticationFailed(CANCELLED_AUTH, cancelled = true)
                    }
                    is AuthResult.Failed -> {
                        record(prepared, AutomationOutcome.BLOCKED, result.message)
                        return ExecuteResult.AuthenticationFailed(result.message, cancelled = false)
                    }
                }
            }
        }

        // The profile can change while the user is authenticating.
        if (!isOwner()) {
            forget(prepared.id)
            return ExecuteResult.OwnerOnly
        }
        // Taking it out of the waiting list is what makes it single-use, even if two calls race.
        if (lock.withLock { pending.remove(prepared.id) } == null) return ExecuteResult.NotPrepared

        val result = try {
            action.execute(prepared.params)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ActionResult.Failure(ActionFailure.Failed("The action failed unexpectedly."))
        }
        val recorded = when (result) {
            is ActionResult.Success -> record(prepared, AutomationOutcome.SUCCEEDED, result.message)
            is ActionResult.Failure -> record(prepared, AutomationOutcome.FAILED, result.failure.userMessage)
        }
        return ExecuteResult.Executed(result, recorded)
    }

    /** The user declined. Safe to call for a request that is no longer waiting. */
    suspend fun cancel(prepared: PreparedAction) {
        val removed = lock.withLock { pending.remove(prepared.id) } ?: return
        if (isOwner()) record(removed.action, AutomationOutcome.CANCELLED, "You cancelled this.")
    }

    private suspend fun isOwner(): Boolean = profiles.awaitProfile() == ProfileId.OWNER

    private suspend fun forget(id: Long) {
        lock.withLock { pending.remove(id) }
    }

    private fun missingPermissions(spec: ActionSpec): List<AppPermission> =
        spec.permissions.filterNot { permissions.isGranted(it) }

    /** Must be called with [lock] held. */
    private fun dropExpired() {
        val cutoff = now() - PENDING_TTL_MS
        pending.values.removeAll { it.createdAt < cutoff }
    }

    private suspend fun record(prepared: PreparedAction, outcome: AutomationOutcome, message: String): Boolean =
        try {
            history.add(prepared.spec.id, prepared.spec.title, outcome, message) is DataResult.Ok
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }

    companion object {
        const val PENDING_TTL_MS = 5L * 60 * 1000
        const val MAX_PENDING = 20
        private const val CANCELLED_AUTH = "Authentication was cancelled."
    }
}
