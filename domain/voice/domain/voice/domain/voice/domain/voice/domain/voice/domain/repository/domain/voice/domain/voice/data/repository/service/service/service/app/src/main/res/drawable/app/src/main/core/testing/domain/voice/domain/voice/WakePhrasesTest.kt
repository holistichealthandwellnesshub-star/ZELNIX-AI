package com.zelnix.ai.domain.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WakePhrasesTest {

    private val defaults = WakePhraseMatcher(WakePhrases.DEFAULTS)

    @Test
    fun normalizeLowercasesDropsApostrophesAndSymbols() {
        assertEquals("hey zelnix whats the weather", WakePhrases.normalize("Hey, ZELNIX! What's the weather?"))
        assertEquals("", WakePhrases.normalize("  ...  "))
    }

    @Test
    fun normalizeKeepsDevanagariCombiningMarks() {
        assertEquals("नमस्ते दोस्त", WakePhrases.normalize("नमस्ते, दोस्त!"))
    }

    @Test
    fun customPhraseValidation() {
        assertEquals("hello computer", WakePhrases.validateCustom("Hello, Computer!"))
        assertNull(WakePhrases.validateCustom("ab"))
        assertNull(WakePhrases.validateCustom("   "))
        assertNull(WakePhrases.validateCustom("1234"))
        assertNull(WakePhrases.validateCustom("a b c d e f"))
        assertNull(WakePhrases.validateCustom("x".repeat(WakePhrases.MAX_CHARS + 1)))
        assertNotNull(WakePhrases.validateCustom("x".repeat(WakePhrases.MAX_CHARS)))
    }

    @Test
    fun wakePhraseWithACommand() {
        val match = defaults.match("Hey Zelnix, what's the weather?")!!
        assertEquals("hey zelnix", match.phrase)
        assertEquals("whats the weather", match.command)
    }

    @Test
    fun wakePhraseAloneHasAnEmptyCommand() {
        val match = defaults.match("zelnix on")!!
        assertEquals("zelnix on", match.phrase)
        assertEquals("", match.command)
    }

    @Test
    fun phraseInTheMiddleOfASentence() {
        assertEquals("open settings", defaults.match("ok so hey zelnix open settings")!!.command)
    }

    @Test
    fun spacingDifferencesStillMatch() {
        assertEquals("hey zelnix", defaults.match("hey zel nix")!!.phrase)
    }

    @Test
    fun oneWrongLetterIsToleratedInLongPhrases() {
        assertNotNull(defaults.match("hey zelnis"))
    }

    @Test
    fun otherSpeechDoesNotWake() {
        assertNull(defaults.match("hello there"))
        assertNull(defaults.match("hey zelda"))
        assertNull(defaults.match(""))
        assertNull(defaults.match("zelnix"))
    }

    @Test
    fun customPhrases() {
        val matcher = WakePhraseMatcher(listOf("hello computer"))
        val match = matcher.match("Hello, computer! what time is it")!!
        assertEquals("what time is it", match.command)
    }

    @Test
    fun shortPhrasesRequireAnExactMatch() {
        val matcher = WakePhraseMatcher(listOf("ok max"))
        assertNotNull(matcher.match("ok max"))
        assertNull(matcher.match("ok mix"))
    }

    @Test
    fun noPhrasesNeverMatch() {
        assertNull(WakePhraseMatcher(emptyList()).match("hey zelnix"))
    }

    @Test
    fun editDistanceHelper() {
        assertTrue(withinEditDistance("same", "same", 0))
        assertTrue(withinEditDistance("abcd", "abxd", 1))
        assertTrue(withinEditDistance("abcd", "abc", 1))
        assertFalse(withinEditDistance("abcd", "abxy", 1))
        assertFalse(withinEditDistance("abcd", "abce", 0))
        assertFalse(withinEditDistance("a", "abcd", 1))
    }
}
