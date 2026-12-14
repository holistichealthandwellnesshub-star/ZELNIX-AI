package com.zelnix.ai.domain.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParamValidatorTest {

    private fun valid(specs: List<ParamSpec>, raw: Map<String, String>) =
        (ParamValidator.validate(specs, raw) as ValidationResult.Valid).params

    private fun errors(specs: List<ParamSpec>, raw: Map<String, String>) =
        (ParamValidator.validate(specs, raw) as ValidationResult.Invalid).errors

    private val text = ParamSpec("app", "App name", maxLength = 10)

    @Test
    fun textIsFlattenedToOneLine() {
        assertEquals(mapOf("app" to "My Maps"), valid(listOf(text), mapOf("app" to "  My \n  Maps ")))
    }

    @Test
    fun aRequiredValueMustBeGiven() {
        assertEquals(listOf("App name is required."), errors(listOf(text), emptyMap()))
        assertEquals(listOf("App name is required."), errors(listOf(text), mapOf("app" to "   \n")))
    }

    @Test
    fun anOptionalValueMayBeLeftOutAndIsThenOmitted() {
        val optional = ParamSpec("note", "Note", required = false)
        assertEquals(emptyMap<String, String>(), valid(listOf(optional), mapOf("note" to "  ")))
    }

    @Test
    fun theTextLimitIsExactAndTheMessageDoesNotRepeatTheInput() {
        assertEquals(mapOf("app" to "x".repeat(10)), valid(listOf(text), mapOf("app" to "x".repeat(10))))
        val message = errors(listOf(text), mapOf("app" to "secret-secret"))[0]
        assertEquals("App name is too long (at most 10 characters).", message)
        assertTrue(!message.contains("secret"))
    }

    @Test
    fun unknownValuesAreRejected() {
        val result = errors(listOf(text), mapOf("app" to "ok", "evil" to "x"))
        assertEquals(listOf("Unexpected value: evil."), result)
    }

    @Test
    fun integersAreParsedAndRangeChecked() {
        val number = ParamSpec("minutes", "Minutes", ParamType.INTEGER, min = 1, max = 60)
        assertEquals(mapOf("minutes" to "5"), valid(listOf(number), mapOf("minutes" to " 5 ")))
        assertEquals(listOf("Minutes must be a whole number."), errors(listOf(number), mapOf("minutes" to "five")))
        assertEquals(listOf("Minutes must be a whole number."), errors(listOf(number), mapOf("minutes" to "2.5")))
        assertEquals(listOf("Minutes must be at least 1."), errors(listOf(number), mapOf("minutes" to "0")))
        assertEquals(listOf("Minutes must be at most 60."), errors(listOf(number), mapOf("minutes" to "61")))
        assertEquals(mapOf("minutes" to "60"), valid(listOf(number), mapOf("minutes" to "60")))
    }

    @Test
    fun booleansAcceptCommonWordsAndAreNormalised() {
        val flag = ParamSpec("loud", "Loud", ParamType.BOOLEAN)
        assertEquals(mapOf("loud" to "true"), valid(listOf(flag), mapOf("loud" to "YES")))
        assertEquals(mapOf("loud" to "false"), valid(listOf(flag), mapOf("loud" to "off")))
        assertEquals(listOf("Loud must be yes or no."), errors(listOf(flag), mapOf("loud" to "maybe")))
    }

    @Test
    fun choicesMatchIgnoringCaseAndReturnTheCanonicalValue() {
        val choice = ParamSpec("app", "App", ParamType.CHOICE, choices = listOf("WhatsApp", "Telegram"))
        assertEquals(mapOf("app" to "WhatsApp"), valid(listOf(choice), mapOf("app" to "whatsapp")))
        assertEquals(
            listOf("App must be one of: WhatsApp, Telegram."),
            errors(listOf(choice), mapOf("app" to "signal"))
        )
    }

    @Test
    fun everyProblemIsReportedAtOnce() {
        val specs = listOf(text, ParamSpec("minutes", "Minutes", ParamType.INTEGER))
        assertEquals(2, errors(specs, mapOf("minutes" to "x")).size)
    }

    @Test
    fun badParameterDefinitionsAreRejected() {
        assertTrue(runCatching { ParamSpec("Bad Name", "Label") }.isFailure)
        assertTrue(runCatching { ParamSpec("ok", " ") }.isFailure)
        assertTrue(runCatching { ParamSpec("ok", "Label", maxLength = 0) }.isFailure)
        assertTrue(runCatching { ParamSpec("ok", "Label", ParamType.CHOICE) }.isFailure)
        assertTrue(runCatching { ParamSpec("ok", "Label", ParamType.INTEGER, min = 5, max = 1) }.isFailure)
    }
}
