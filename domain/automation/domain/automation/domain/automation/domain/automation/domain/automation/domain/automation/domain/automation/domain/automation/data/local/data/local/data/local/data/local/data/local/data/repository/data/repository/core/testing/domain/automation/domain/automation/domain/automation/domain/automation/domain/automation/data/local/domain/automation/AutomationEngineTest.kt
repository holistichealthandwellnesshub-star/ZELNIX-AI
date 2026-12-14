package com.zelnix.ai.domain.automation

import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.domain.profile.ProfileManager
import com.zelnix.ai.testing.FakeAction
import com.zelnix.ai.testing.FakeActiveProfileStore
import com.zelnix.ai.testing.FakeAuthPort
import com.zelnix.ai.testing.FakeAutomationHistory
import com.zelnix.ai.testing.FakePermissionChecker
import com.zelnix.ai.testing.FakeProfileDataCleaner
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationEngineTest {

    private val permissions = FakePermissionChecker(granted = AppPermission.entries.toSet())
    private val history = FakeAutomationHistory()
    private val auth = FakeAuthPort()
    private val profiles = ProfileManager(
        FakeActiveProfileStore(),
        FakeProfileDataCleaner(),
        CoroutineScope(Dispatchers.Unconfined)
    )
    private var time = 1_000L

    private fun spec(
        id: String = "open_thing",
        confirmation: ConfirmationLevel = ConfirmationLevel.ASK,
        needsAuth: Boolean = false,
        needs: List<AppPermission> = emptyList()
    ) = ActionSpec(
        id = id,
        title = "Do $id",
        description = "Does $id.",
        category = ActionCategory.APPS,
        params = listOf(ParamSpec("target", "Target")),
        confirmation = confirmation,
        requiresAuthentication = needsAuth,
        permissions = needs
    )

    private fun action(
        id: String = "open_thing",
        confirmation: ConfirmationLevel = ConfirmationLevel.ASK,
        needsAuth: Boolean = false,
        needs: List<AppPermission> = emptyList()
    ) = FakeAction(spec(id, confirmation, needsAuth, needs)) { "Open ${it["target"]}" }

    private fun engine(vararg actions: FakeAction) =
        AutomationEngine(ActionRegistry(actions.toList()), permissions, profiles, auth, history) { time }

    private fun prepare(engine: AutomationEngine, id: String = "open_thing", target: String = "maps") =
        runBlocking { engine.prepare(id, mapOf("target" to target)) }

    private fun ready(result: PrepareResult) = (result as PrepareResult.Ready).action

    private fun run(engine: AutomationEngine, prepared: PreparedAction, confirmed: Boolean = true) =
        runBlocking { engine.execute(prepared, confirmed) }

    // Preparing

    @Test
    fun preparingCleansTheValuesDescribesTheActionAndRunsNothing() {
        val thing = action()
        val result = prepare(engine(thing), target = "  Maps \n App ") as PrepareResult.Ready

        assertEquals(mapOf("target" to "Maps App"), result.action.params)
        assertEquals("Open Maps App", result.action.description)
        assertTrue(result.missingPermissions.isEmpty())
        assertTrue(thing.runs.isEmpty())
        assertTrue(history.records.isEmpty())
    }

    @Test
    fun invalidValuesAndUnknownActionsAreReported() {
        val engine = engine(action())
        assertTrue(runBlocking { engine.prepare("open_thing", emptyMap()) } is PrepareResult.Invalid)
        assertEquals(
            PrepareResult.Unknown("nope"),
            runBlocking { engine.prepare("nope", mapOf("target" to "x")) }
        )
    }

    @Test
    fun preparedRequestsGetDifferentNumbers() {
        val engine = engine(action())
        assertTrue(ready(prepare(engine)).id != ready(prepare(engine)).id)
    }

    // Owner only

    @Test
    fun guestsCannotPrepareOrRun() {
        val thing = action()
        val engine = engine(thing)
        val prepared = ready(prepare(engine))

        runBlocking { profiles.enterGuest() }

        assertEquals(PrepareResult.OwnerOnly, prepare(engine))
        assertEquals(ExecuteResult.OwnerOnly, run(engine, prepared))
        assertTrue(thing.runs.isEmpty())
    }

    // Confirmation

    @Test
    fun anActionThatAsksDoesNotRunUntilConfirmedAndTheRequestStaysValid() {
        val thing = action()
        val engine = engine(thing)
        val prepared = ready(prepare(engine))

        assertEquals(ExecuteResult.ConfirmationRequired, run(engine, prepared, confirmed = false))
        assertTrue(thing.runs.isEmpty())

        assertTrue(run(engine, prepared, confirmed = true) is ExecuteResult.Executed)
        assertEquals(1, thing.runs.size)
    }

    @Test
    fun anActionWithoutConfirmationRunsDirectly() {
        val thing = action(confirmation = ConfirmationLevel.NONE)
        val engine = engine(thing)
        assertTrue(run(engine, ready(prepare(engine)), confirmed = false) is ExecuteResult.Executed)
        assertEquals(1, thing.runs.size)
    }

    // Permissions

    @Test
    fun missingPermissionsAreReportedAndCheckedAgainWhenRunning() {
        permissions.granted = emptySet()
        val thing = action(needs = listOf(AppPermission.MICROPHONE))
        val engine = engine(thing)

        val result = prepare(engine) as PrepareResult.Ready
        assertEquals(listOf(AppPermission.MICROPHONE), result.missingPermissions)
        assertEquals(
            ExecuteResult.PermissionsMissing(listOf(AppPermission.MICROPHONE)),
            run(engine, result.action)
        )
        assertTrue(thing.runs.isEmpty())

        permissions.granted = setOf(AppPermission.MICROPHONE)
        assertTrue(run(engine, result.action) is ExecuteResult.Executed)
        assertEquals(1, thing.runs.size)
    }

    @Test
    fun aPermissionRemovedAfterPreparingStopsTheAction() {
        val thing = action(needs = listOf(AppPermission.MICROPHONE))
        val engine = engine(thing)
        val prepared = ready(prepare(engine))

        permissions.granted = emptySet()

        assertTrue(run(engine, prepared) is ExecuteResult.PermissionsMissing)
        assertTrue(thing.runs.isEmpty())
    }

    // Single use

    @Test
    fun aRequestRunsOnlyOnce() {
        val thing = action()
        val engine = engine(thing)
        val prepared = ready(prepare(engine))

        assertTrue(run(engine, prepared) is ExecuteResult.Executed)
        assertEquals(ExecuteResult.NotPrepared, run(engine, prepared))
        assertEquals(1, thing.runs.size)
    }

    @Test
    fun anAlteredCopyIsRefused() {
        val thing = action()
        val engine = engine(thing)
        val prepared = ready(prepare(engine, target = "maps"))

        val forged = prepared.copy(params = mapOf("target" to "something else"))

        assertEquals(ExecuteResult.NotPrepared, run(engine, forged))
        assertTrue(thing.runs.isEmpty())
        assertTrue(run(engine, prepared) is ExecuteResult.Executed)
    }

    @Test
    fun aMadeUpRequestIsRefused() {
        val thing = action()
        val engine = engine(thing)
        val invented = PreparedAction(999, thing.spec, mapOf("target" to "x"), "Open x")
        assertEquals(ExecuteResult.NotPrepared, run(engine, invented))
        assertTrue(thing.runs.isEmpty())
    }

    @Test
    fun aRequestExpiresAfterFiveMinutes() {
        val thing = action()
        val engine = engine(thing)
        val prepared = ready(prepare(engine))

        time += AutomationEngine.PENDING_TTL_MS
        assertEquals(ExecuteResult.ConfirmationRequired, run(engine, prepared, confirmed = false))

        time += 1
        assertEquals(ExecuteResult.NotPrepared, run(engine, prepared))
        assertTrue(thing.runs.isEmpty())
    }

    @Test
    fun onlyTheNewestTwentyRequestsAreKept() {
        val engine = engine(action())
        val all = (1..AutomationEngine.MAX_PENDING + 1).map { ready(prepare(engine, target = "t$it")) }

        assertEquals(ExecuteResult.NotPrepared, run(engine, all.first()))
        assertTrue(run(engine, all.last()) is ExecuteResult.Executed)
    }

    @Test
    fun twoRunsAtTheSameTimeCannotBothRun() = runBlocking<Unit> {
        val thing = action()
        val gate = CompletableDeferred<Unit>()
        thing.gate = gate
        val engine = engine(thing)
        val prepared = ready(engine.prepare("open_thing", mapOf("target" to "maps")))

        val first = async { engine.execute(prepared, true) }
        yield()
        val second = engine.execute(prepared, true)

        assertEquals(ExecuteResult.NotPrepared, second)
        gate.complete(Unit)
        assertTrue(first.await() is ExecuteResult.Executed)
        assertEquals(1, thing.runs.size)
    }

    // Authentication

    @Test
    fun anActionThatDoesNotNeedAuthenticationNeverAsksForIt() {
        auth.currentPolicy = AuthPolicy.Unavailable("no")
        val engine = engine(action(needsAuth = false))
        assertTrue(run(engine, ready(prepare(engine))) is ExecuteResult.Executed)
        assertEquals(0, auth.policyCalls)
    }

    @Test
    fun authenticationIsAskedForOnlyAfterTheUserConfirmed() {
        auth.currentPolicy = AuthPolicy.Available
        val engine = engine(action(needsAuth = true))
        val prepared = ready(prepare(engine))

        assertEquals(ExecuteResult.ConfirmationRequired, run(engine, prepared, confirmed = false))
        assertTrue(auth.reasons.isEmpty())
    }

    @Test
    fun whenAuthenticationIsUnavailableTheActionDoesNotRunAndIsRecordedAsBlocked() {
        auth.currentPolicy = AuthPolicy.Unavailable("Set a screen lock first.")
        val thing = action(needsAuth = true)
        val engine = engine(thing)

        val result = run(engine, ready(prepare(engine)))

        assertEquals(ExecuteResult.AuthenticationUnavailable("Set a screen lock first."), result)
        assertTrue(thing.runs.isEmpty())
        assertEquals(AutomationOutcome.BLOCKED, history.records.single().outcome)
    }

    @Test
    fun theDefaultAuthenticationBlocksSensitiveActions() {
        val thing = action(needsAuth = true)
        val engine = AutomationEngine(
            ActionRegistry(listOf(thing)), permissions, profiles, UnavailableAuthPort(), history
        ) { time }
        val prepared = ready(runBlocking { engine.prepare("open_thing", mapOf("target" to "x")) })

        assertTrue(run(engine, prepared) is ExecuteResult.AuthenticationUnavailable)
        assertTrue(thing.runs.isEmpty())
    }

    @Test
    fun whenTheUserTurnedTheRequirementOffNoAuthenticationHappens() {
        auth.currentPolicy = AuthPolicy.NotRequired
        val thing = action(needsAuth = true)
        val engine = engine(thing)
        assertTrue(run(engine, ready(prepare(engine))) is ExecuteResult.Executed)
        assertTrue(auth.reasons.isEmpty())
    }

    @Test
    fun successfulAuthenticationShowsWhatIsBeingConfirmedAndThenRuns() {
        auth.currentPolicy = AuthPolicy.Available
        auth.nextResult = AuthResult.Success
        val thing = action(needsAuth = true)
        val engine = engine(thing)

        assertTrue(run(engine, ready(prepare(engine, target = "maps"))) is ExecuteResult.Executed)

        assertEquals(listOf("Open maps"), auth.reasons)
        assertEquals(1, thing.runs.size)
    }

    @Test
    fun aCancelledOrFailedAuthenticationKeepsTheRequestSoTheUserCanTryAgain() {
        auth.currentPolicy = AuthPolicy.Available
        val thing = action(needsAuth = true)
        val engine = engine(thing)
        val prepared = ready(prepare(engine))

        auth.nextResult = AuthResult.Cancelled
        assertEquals(
            ExecuteResult.AuthenticationFailed("Authentication was cancelled.", cancelled = true),
            run(engine, prepared)
        )
        auth.nextResult = AuthResult.Failed("Not recognised.")
        assertEquals(
            ExecuteResult.AuthenticationFailed("Not recognised.", cancelled = false),
            run(engine, prepared)
        )
        assertTrue(thing.runs.isEmpty())
        assertEquals(2, history.records.count { it.outcome == AutomationOutcome.BLOCKED })

        auth.nextResult = AuthResult.Success
        assertTrue(run(engine, prepared) is ExecuteResult.Executed)
        assertEquals(1, thing.runs.size)
    }

    // History

    @Test
    fun aSuccessIsRecordedWithItsMessage() {
        val thing = action()
        thing.result = ActionResult.Success("Opened Maps")
        val engine = engine(thing)

        val result = run(engine, ready(prepare(engine))) as ExecuteResult.Executed

        assertTrue(result.recorded)
        val record = history.records.single()
        assertEquals(AutomationOutcome.SUCCEEDED, record.outcome)
        assertEquals("Opened Maps", record.message)
        assertEquals("open_thing", record.actionId)
        assertEquals("Do open_thing", record.title)
    }

    @Test
    fun aFailureResultIsRecordedAsFailedWithItsReason() {
        val thing = action()
        thing.result = ActionResult.Failure(ActionFailure.NotFound("Maps"))
        val engine = engine(thing)

        val result = run(engine, ready(prepare(engine))) as ExecuteResult.Executed

        assertTrue(result.result is ActionResult.Failure)
        assertEquals(AutomationOutcome.FAILED, history.records.single().outcome)
        assertEquals("I could not find Maps.", history.records.single().message)
    }

    @Test
    fun anActionThatThrowsBecomesAGenericFailureAndNeverLeaksItsMessage() {
        val thing = action()
        thing.throwOnRun = IllegalStateException("secret internal detail")
        val engine = engine(thing)

        val result = run(engine, ready(prepare(engine))) as ExecuteResult.Executed

        val failure = (result.result as ActionResult.Failure).failure
        assertEquals("The action failed unexpectedly.", failure.userMessage)
        assertFalse(history.records.single().message.contains("secret"))
    }

    @Test
    fun ifHistoryCannotBeWrittenTheResultStillStandsAndSaysSo() {
        history.failAdds = true
        val thing = action()
        thing.result = ActionResult.Success("Opened Maps")
        val engine = engine(thing)

        val result = run(engine, ready(prepare(engine))) as ExecuteResult.Executed

        assertFalse(result.recorded)
        assertEquals(ActionResult.Success("Opened Maps"), result.result)
        assertEquals(1, thing.runs.size)
    }

    @Test
    fun decliningRecordsCancelledOnceAndTheRequestCanNoLongerRun() {
        val thing = action()
        val engine = engine(thing)
        val prepared = ready(prepare(engine))

        runBlocking { engine.cancel(prepared) }
        runBlocking { engine.cancel(prepared) }

        assertEquals(listOf(AutomationOutcome.CANCELLED), history.records.map { it.outcome })
        assertEquals(ExecuteResult.NotPrepared, run(engine, prepared))
        assertTrue(thing.runs.isEmpty())
    }

    @Test
    fun cancellingARequestThatWasNeverPreparedRecordsNothing() {
        val thing = action()
        val engine = engine(thing)
        runBlocking { engine.cancel(PreparedAction(5, thing.spec, emptyMap(), "x")) }
        assertTrue(history.records.isEmpty())
    }
}
