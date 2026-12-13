package com.zelnix.ai.domain.model.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatTitlesTest {

    @Test
    fun blankOrNullHasNoTitle() {
        assertNull(ChatTitles.clean(null))
        assertNull(ChatTitles.clean(""))
        assertNull(ChatTitles.clean("   \n\t "))
    }

    @Test
    fun whitespaceIsCollapsed() {
        assertEquals("Hello big world", ChatTitles.clean("  Hello \n  big\tworld  "))
    }

    @Test
    fun longTitlesAreShortened() {
        val title = ChatTitles.clean("a".repeat(200))!!
        assertEquals(ChatTitles.MAX_LENGTH, title.length)
    }

    @Test
    fun emojiIsNeverSplit() {
        val text = "a".repeat(ChatTitles.MAX_LENGTH - 1) + "😀" + "tail"
        val title = ChatTitles.clean(text)!!
        assertFalse(title.last().isHighSurrogate())
        assertTrue(title.length <= ChatTitles.MAX_LENGTH)
    }

    @Test
    fun firstMessageTitleFallsBackToDefault() {
        assertEquals("Plan my day", ChatTitles.fromFirstMessage("Plan my day"))
        assertEquals(ChatTitles.DEFAULT, ChatTitles.fromFirstMessage("   "))
    }
}
