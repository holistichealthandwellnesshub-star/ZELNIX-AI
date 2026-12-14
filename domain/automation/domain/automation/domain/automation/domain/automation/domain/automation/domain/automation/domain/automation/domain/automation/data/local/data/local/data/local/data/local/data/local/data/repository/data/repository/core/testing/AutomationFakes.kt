package com.zelnix.ai.testing

import com.zelnix.ai.domain.automation.ActionResult
import com.zelnix.ai.domain.automation.ActionSpec
import com.zelnix.ai.domain.automation.AuthPolicy
import com.zelnix.ai.domain.automation.AuthPort
import com.zelnix.ai.domain.automation.AuthResult
import com.zelnix.ai.domain.automation.AutomationAction
import com.zelnix.ai.domain.automation.AutomationHistoryRepository
import com.zelnix.ai.domain.automation.AutomationOutcome
import com.zelnix.ai.domain.automation.AutomationRecord
import com.zelnix.ai.domain.automation.AutomationRecordRules
import com.zelnix.ai.domain.model.DataResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAction(
    override val spec: ActionSpec,
    private val describeWith: (Map<String, String>) -> String = { "Run ${spec.title}" }
) : AutomationAction {
    val runs = mutableListOf<Map<String, String>>()
    var result: ActionResult = ActionResult.Success("Done")
    var throwOnRun: Exception? = null

    /** When set, execute waits here after recording the run. */
    var gate: CompletableDeferred<Unit>? = null

    override fun describe(params: Map<String, String>): String = describeWith(params)

    override suspend fun execute(params: Map<String, String>): ActionResult {
        runs.add(params)
        gate?.await()
        throwOnRun?.let { throw it }
        return result
    }
}

class FakeAuthPort : AuthPort {
    var currentPolicy: AuthPolicy = AuthPolicy.NotRequired
    var nextResult: AuthResult = AuthResult.Success
    val reasons = mutableListOf<String>()
    var policyCalls = 0

    override suspend fun policy(): AuthPolicy {
        policyCalls++
        return currentPolicy
    }

    override suspend fun authenticate(reason: String): AuthResult {
        reasons.add(reason)
        return nextResult
    }
}

class FakeAutomationHistory : AutomationHistoryRepository {
    private val state = MutableStateFlow<List<AutomationRecord>>(emptyList())
    private var nextId = 1L
    private var clock = 0L

    var failAdds = false

    val records: List<AutomationRecord> get() = state.value

    override fun observe(): Flow<List<AutomationRecord>> = state

    override suspend fun add(
        actionId: String,
        title: String,
        outcome: AutomationOutcome,
        message: String
    ): DataResult<Unit> {
        if (failAdds) return DataResult.Failed("disk full")
        state.value = listOf(
            AutomationRecord(nextId++, actionId, title, outcome, AutomationRecordRules.clip(message), ++clock)
        ) + state.value
        return DataResult.Ok(Unit)
    }

    override suspend fun clear(): DataResult<Unit> {
        state.value = emptyList()
        return DataResult.Ok(Unit)
    }
}
