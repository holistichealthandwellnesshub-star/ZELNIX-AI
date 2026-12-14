package com.zelnix.ai.domain.automation

import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.testing.FakeAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionSpecTest {

    private fun spec(
        id: String = "open_app",
        params: List<ParamSpec> = listOf(ParamSpec("app", "App")),
        triggers: List<String> = listOf("open {app}"),
        confirmation: ConfirmationLevel = ConfirmationLevel.ASK,
        auth: Boolean = false,
        category: ActionCategory = ActionCategory.APPS
    ) = ActionSpec(
        id = id,
        title = "Open app",
        description = "Opens an app.",
        category = category,
        params = params,
        confirmation = confirmation,
        requiresAuthentication = auth,
        permissions = listOf(AppPermission.MICROPHONE),
        triggers = triggers
    )

    @Test
    fun aValidSpecIsAccepted() {
        assertEquals("open_app", spec().id)
    }

    @Test
    fun badDefinitionsAreRejected() {
        assertTrue(runCatching { spec(id = "Open App") }.isFailure)
        assertTrue(runCatching { spec(params = listOf(ParamSpec("a", "A"), ParamSpec("a", "B"))) }.isFailure)
        assertTrue(runCatching { spec(triggers = listOf("open {missing}")) }.isFailure)
        assertTrue(runCatching { spec(triggers = listOf("{app}")) }.isFailure)
    }

    @Test
    fun anActionThatNeedsAuthenticationMustAlsoAskForConfirmation() {
        assertTrue(runCatching { spec(confirmation = ConfirmationLevel.NONE, auth = true) }.isFailure)
        assertNotNull(spec(confirmation = ConfirmationLevel.ASK, auth = true))
    }

    @Test
    fun theRegistryFindsActionsAndRejectsDuplicates() {
        val first = FakeAction(spec(id = "first"))
        val second = FakeAction(spec(id = "second", category = ActionCategory.DEVICE))
        val registry = ActionRegistry(listOf(first, second))

        assertEquals(first, registry.find("first"))
        assertNull(registry.find("missing"))
        assertEquals(listOf("first", "second"), registry.specs.map { it.id })
        assertEquals(setOf(ActionCategory.APPS, ActionCategory.DEVICE), registry.byCategory().keys)
        assertTrue(runCatching { ActionRegistry(listOf(first, FakeAction(spec(id = "first")))) }.isFailure)
    }

    @Test
    fun failureMessagesAreReadable() {
        assertEquals("I could not find Maps.", ActionFailure.NotFound("Maps").userMessage)
        val ambiguous = ActionFailure.Ambiguous(listOf("A", "B", "C", "D", "E", "F", "G")).userMessage
        assertTrue(ambiguous.contains("A, B, C, D, E"))
        assertTrue(!ambiguous.contains("F"))
        assertEquals("Nope.", ActionFailure.Unavailable("Nope.").userMessage)
    }
}
