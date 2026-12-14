package com.zelnix.ai.domain.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandTemplatesTest {

    private fun match(template: String, text: String) = CommandTemplates.compile(template).match(text)

    @Test
    fun aTrailingPlaceholderCapturesTheRestOfTheText() {
        assertEquals(mapOf("app" to "google maps"), match("open {app}", "open google maps"))
    }

    @Test
    fun aLeadingPlaceholderCapturesUpToTheFixedWord() {
        assertEquals(mapOf("app" to "maps"), match("{app} kholo", "maps kholo"))
        assertEquals(mapOf("name" to "mum"), match("{name} ko call karo", "mum ko call karo"))
    }

    @Test
    fun aMiddlePlaceholder() {
        assertEquals(mapOf("name" to "asha"), match("call {name} now", "call asha now"))
    }

    @Test
    fun severalPlaceholdersSeparatedByFixedWords() {
        assertEquals(
            mapOf("name" to "asha", "app" to "whatsapp"),
            match("message {name} on {app}", "message asha on whatsapp")
        )
    }

    @Test
    fun aTemplateWithoutPlaceholdersMatchesExactly() {
        assertEquals(emptyMap<String, String>(), match("battery status", "battery status"))
        assertNull(match("battery status", "battery status now"))
        assertNull(match("battery status", "battery"))
    }

    @Test
    fun thePlaceholderNeedsAtLeastOneWord() {
        assertNull(match("open {app}", "open"))
    }

    @Test
    fun otherTextDoesNotMatch() {
        assertNull(match("open {app}", "close maps"))
        assertNull(match("open {app}", "please open maps"))
    }

    @Test
    fun devanagariTemplatesWork() {
        assertEquals(mapOf("app" to "मैप्स"), match("{app} खोलो", "मैप्स खोलो"))
    }

    @Test
    fun fixedWordsAreCountedForRanking() {
        assertEquals(1, CommandTemplates.compile("open {app}").literalCount)
        assertEquals(2, CommandTemplates.compile("open settings").literalCount)
        assertEquals(2, CommandTemplates.compile("{name} ko call karo").literalCount - 1 + 0 + 0 + 1)
    }

    @Test
    fun placeholderNamesAreReported() {
        assertEquals(listOf("name", "app"), CommandTemplates.compile("message {name} on {app}").paramNames)
    }

    @Test
    fun badTemplatesAreRejected() {
        assertTrue(runCatching { CommandTemplates.compile("   ") }.isFailure)
        assertTrue(runCatching { CommandTemplates.compile("{app}") }.isFailure)
        assertTrue(runCatching { CommandTemplates.compile("open {a} {b}") }.isFailure)
        assertTrue(runCatching { CommandTemplates.compile("open {a} and {a}") }.isFailure)
    }
}
