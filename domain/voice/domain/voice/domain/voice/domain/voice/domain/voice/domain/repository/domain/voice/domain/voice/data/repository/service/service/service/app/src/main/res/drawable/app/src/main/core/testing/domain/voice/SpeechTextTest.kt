herepackage com.zelnix.ai.domain.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechTextTest {

    @Test
    fun plainTextIsUnchanged() {
        assertEquals("Hello there!", SpeechText.clean("Hello there!"))
    }

    @Test
    fun codeBlocksAreReplacedByOneNotice() {
        val text = "Here:\n```kotlin\nval x = 1\n```\nDone."
        assertEquals("Here: ${SpeechText.CODE_NOTICE} Done.", SpeechText.clean(text))
    }

    @Test
    fun severalCodeBlocksGiveASingleNotice() {
        val cleaned = SpeechText.clean("a\n```x```\nb\n```y```\nc")
        assertEquals(1, cleaned.split(SpeechText.CODE_NOTICE).size - 1)
        assertFalse(cleaned.contains("```"))
    }

    @Test
    fun anUnfinishedCodeBlockIsStillRemoved() {
        val cleaned = SpeechText.clean("Look:\n```\nunfinished code")
        assertTrue(cleaned.contains(SpeechText.CODE_NOTICE))
        assertFalse(cleaned.contains("unfinished"))
    }

    @Test
    fun listsAndHeadingsBecomeSentences() {
        assertEquals("Title. one. two.", SpeechText.clean("# Title\n- one\n- two"))
        assertEquals("First. Second.", SpeechText.clean("1. First\n2) Second"))
    }

    @Test
    fun linksKeepTheirLabelAndUrlsAreNotReadOut() {
        assertEquals("Docs here.", SpeechText.clean("[Docs](https://x.com/a) here"))
        assertEquals("See link now.", SpeechText.clean("See https://example.com/page now"))
    }

    @Test
    fun emphasisMarkersAreRemovedButUnderscoresInWordsStay() {
        assertEquals("Bold and code.", SpeechText.clean("**Bold** and `code`"))
        assertEquals("italic.", SpeechText.clean("_italic_"))
        assertEquals("use snake_case here.", SpeechText.clean("use snake_case here"))
    }

    @Test
    fun linesWithNoLettersAreDropped() {
        assertEquals("Above. Below.", SpeechText.clean("Above\n---\nBelow"))
    }

    @Test
    fun hindiSentenceEndingIsNotGivenAnExtraPeriod() {
        assertEquals("यह एक वाक्य है।", SpeechText.clean("यह एक वाक्य है।"))
    }

    @Test
    fun longTextIsCutAtASentenceAndTheUserIsTold() {
        val text = "Sentence number one is here. ".repeat(40)
        val spoken = SpeechText.forSpeech(text, 100)
        assertTrue(spoken.endsWith(SpeechText.TRUNCATION_NOTICE))
        val beforeNotice = spoken.removeSuffix(" " + SpeechText.TRUNCATION_NOTICE)
        assertTrue(beforeNotice.length <= 100)
        assertTrue(beforeNotice.endsWith("."))
    }

    @Test
    fun aTextWithoutBreaksIsHardCut() {
        val spoken = SpeechText.truncate("x".repeat(300), 100)
        assertEquals("x".repeat(100) + " " + SpeechText.TRUNCATION_NOTICE, spoken)
    }

    @Test
    fun shortTextIsNotTruncated() {
        assertEquals("short", SpeechText.truncate("short", 100))
    }

    @Test(expected = IllegalArgumentException::class)
    fun tinyLimitsAreRejected() {
        SpeechText.truncate("anything long enough? no", 10)
    }
}
