package com.zelnix.ai.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class LikeEscapeTest {

    @Test
    fun plainTextIsUnchanged() {
        assertEquals("hello world", LikeEscape.escape("hello world"))
    }

    @Test
    fun wildcardsAndBackslashAreEscaped() {
        assertEquals("100\\%", LikeEscape.escape("100%"))
        assertEquals("a\\_b", LikeEscape.escape("a_b"))
        assertEquals("c:\\\\dir", LikeEscape.escape("c:\\dir"))
    }

    @Test
    fun quotesAreLeftAloneBecauseTheQueryIsParameterised() {
        assertEquals("it's", LikeEscape.escape("it's"))
    }
}
