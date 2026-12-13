package com.zelnix.ai.domain.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextChunkerTest {

    private fun squash(s: String) = s.filterNot { it.isWhitespace() }

    @Test
    fun emptyAndBlankGiveNothing() {
        assertTrue(TextChunker.split("", 100).isEmpty())
        assertTrue(TextChunker.split("   \n ", 100).isEmpty())
    }

    @Test
    fun shortTextIsOneChunk() {
        assertEquals(listOf("Hello there."), TextChunker.split("Hello there.", 100))
    }

    @Test
    fun prefersSentenceBoundaries() {
        val text = "First sentence is here. Second sentence is also here. Third one ends."
        val chunks = TextChunker.split(text, 40)
        assertTrue(chunks.all { it.length <= 40 })
        assertTrue(chunks.first().endsWith("here."))
    }

    @Test
    fun noChunkExceedsTheLimitAndNoContentIsLost() {
        val text = (1..60).joinToString(" ") { "word$it" } + "."
        val chunks = TextChunker.split(text, 50)
        assertTrue(chunks.all { it.length <= 50 })
        assertEquals(squash(text), squash(chunks.joinToString("")))
    }

    @Test
    fun hindiDandaIsASentenceBoundary() {
        val text = "यह पहला वाक्य है। यह दूसरा वाक्य है। यह तीसरा वाक्य है।"
        val chunks = TextChunker.split(text, 30)
        assertTrue(chunks.all { it.length <= 30 })
        assertEquals(squash(text), squash(chunks.joinToString("")))
    }

    @Test
    fun aVeryLongWordIsHardCut() {
        val chunks = TextChunker.split("x".repeat(100), 30)
        assertTrue(chunks.all { it.length <= 30 })
        assertEquals(100, chunks.sumOf { it.length })
    }

    @Test
    fun emojiIsNeverSplitInTheMiddle() {
        val text = "a".repeat(29) + "😀".repeat(10)
        val chunks = TextChunker.split(text, 30)
        chunks.forEach { chunk ->
            assertFalse(chunk.last().isHighSurrogate())
            assertFalse(chunk.first().isLowSurrogate())
        }
        assertEquals(text, chunks.joinToString(""))
    }

    @Test(expected = IllegalArgumentException::class)
    fun tooSmallLimitIsRejected() {
        TextChunker.split("anything", 5)
    }
}
