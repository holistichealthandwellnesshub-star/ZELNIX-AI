package com.zelnix.ai.domain.automation

import com.zelnix.ai.domain.automation.CommandRecognizer.Recognition
import org.junit.Assert.assertEquals
import org.junit.Test

class CommandRecognizerTest {

    private fun spec(id: String, params: List<String>, vararg triggers: String) = ActionSpec(
        id = id,
        title = id,
        description = "Does $id.",
        category = ActionCategory.APPS,
        params = params.map { ParamSpec(it, it) },
        triggers = triggers.toList()
    )

    private val recognizer = CommandRecognizer(
        listOf(
            spec("open_app", listOf("app"), "open {app}", "launch {app}", "{app} kholo"),
            spec("open_settings", emptyList(), "open settings"),
            spec("call", listOf("name"), "call {name}", "{name} ko call karo"),
            spec("battery", emptyList(), "battery", "battery status", "how much battery")
        )
    )

    private fun recognize(text: String) = recognizer.recognize(text)

    @Test
    fun aSimpleCommandCapturesItsParameter() {
        assertEquals(Recognition.Match("open_app", mapOf("app" to "maps")), recognize("Open Maps"))
        assertEquals(Recognition.Match("call", mapOf("name" to "mum")), recognize("call mum"))
    }

    @Test
    fun punctuationAndCaseDoNotMatter() {
        assertEquals(Recognition.Match("open_app", mapOf("app" to "google maps")), recognize("  OPEN, Google Maps! "))
    }

    @Test
    fun politenessIsIgnored() {
        assertEquals(Recognition.Match("open_app", mapOf("app" to "maps")), recognize("Can you please open maps"))
        assertEquals(Recognition.Match("open_app", mapOf("app" to "maps")), recognize("open maps please"))
        assertEquals(Recognition.Match("battery", emptyMap()), recognize("Hey ZELNIX battery"))
    }

    @Test
    fun theTemplateWithMoreFixedWordsWins() {
        assertEquals(Recognition.Match("open_settings", emptyMap()), recognize("open settings"))
        assertEquals(Recognition.Match("open_app", mapOf("app" to "settings app")), recognize("open settings app"))
    }

    @Test
    fun hinglishTemplatesWork() {
        assertEquals(Recognition.Match("open_app", mapOf("app" to "maps")), recognize("maps kholo"))
        assertEquals(Recognition.Match("call", mapOf("name" to "asha")), recognize("asha ko call karo"))
    }

    @Test
    fun templatesWithoutParametersWork() {
        assertEquals(Recognition.Match("battery", emptyMap()), recognize("battery status"))
        assertEquals(Recognition.Match("battery", emptyMap()), recognize("how much battery"))
    }

    @Test
    fun unknownOrEmptyTextDoesNotMatch() {
        assertEquals(Recognition.NoMatch, recognize("tell me a joke"))
        assertEquals(Recognition.NoMatch, recognize(""))
        assertEquals(Recognition.NoMatch, recognize("please"))
        assertEquals(Recognition.NoMatch, recognize("open"))
    }

    @Test
    fun twoDifferentActionsAtTheSameStrengthAreAmbiguous() {
        val ambiguous = CommandRecognizer(
            listOf(
                spec("first", emptyList(), "show status"),
                spec("second", emptyList(), "show status")
            )
        )
        assertEquals(Recognition.Ambiguous(listOf("first", "second")), ambiguous.recognize("show status"))
    }

    @Test
    fun theSameActionMatchingTwiceIsNotAmbiguous() {
        val twice = CommandRecognizer(listOf(spec("battery", emptyList(), "battery now", "battery now")))
        assertEquals(Recognition.Match("battery", emptyMap()), twice.recognize("battery now"))
    }
}
