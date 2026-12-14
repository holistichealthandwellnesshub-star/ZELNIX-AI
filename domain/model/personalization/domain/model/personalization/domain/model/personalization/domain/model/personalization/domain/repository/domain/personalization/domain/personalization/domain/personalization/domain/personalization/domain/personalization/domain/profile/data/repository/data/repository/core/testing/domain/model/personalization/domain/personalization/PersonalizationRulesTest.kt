package com.zelnix.ai.domain.personalization

import com.zelnix.ai.domain.model.DataResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalizationRulesTest {

    private fun ok(result: DataResult<String>) = (result as DataResult.Ok).value
    private fun failure(result: DataResult<String>) = (result as DataResult.Failed).message

    @Test
    fun blankInputClearsTheField() {
        assertEquals("", ok(PersonalizationRules.prepareName("   \n ")))
        assertEquals("", ok(PersonalizationRules.prepareInstructions("")))
    }

    @Test
    fun textIsFlattenedToOneLine() {
        assertEquals("Be brief and kind", ok(PersonalizationRules.prepareInstructions(" Be brief\n and   kind ")))
    }

    @Test
    fun theLimitsAreExactAndTheMessageGivesTheLength() {
        assertEquals("x".repeat(40), ok(PersonalizationRules.prepareName("x".repeat(40))))
        assertTrue(failure(PersonalizationRules.prepareName("x".repeat(41))).contains("41"))

        assertEquals("x".repeat(300), ok(PersonalizationRules.prepareCharacter("x".repeat(300))))
        assertTrue(failure(PersonalizationRules.prepareCharacter("x".repeat(301))).contains("301"))

        assertEquals("x".repeat(500), ok(PersonalizationRules.prepareInstructions("x".repeat(500))))
        assertTrue(failure(PersonalizationRules.prepareInstructions("x".repeat(501))).contains("501"))
    }

    @Test
    fun theMessageNamesWhatWasTooLong() {
        assertTrue(failure(PersonalizationRules.prepareName("x".repeat(41))).contains("name"))
        assertTrue(failure(PersonalizationRules.prepareCharacter("x".repeat(301))).contains("character description"))
        assertTrue(failure(PersonalizationRules.prepareInstructions("x".repeat(501))).contains("instructions"))
    }

    @Test
    fun secretsAreRefusedBeforeTheyReachAnAiProvider() {
        val message = failure(PersonalizationRules.prepareInstructions("my password is hunter2"))
        assertTrue(message.contains("does not save it"))
        assertTrue(PersonalizationRules.prepareCharacter("key sk-proj-abc123def456ghi789jkl012mno345") is DataResult.Failed)
    }

    @Test
    fun ordinaryTextAndHindiAreAccepted() {
        assertEquals("मुझे छोटे जवाब पसंद हैं", ok(PersonalizationRules.prepareInstructions("मुझे छोटे जवाब पसंद हैं")))
        assertEquals("Asha", ok(PersonalizationRules.prepareName("Asha")))
    }
}
