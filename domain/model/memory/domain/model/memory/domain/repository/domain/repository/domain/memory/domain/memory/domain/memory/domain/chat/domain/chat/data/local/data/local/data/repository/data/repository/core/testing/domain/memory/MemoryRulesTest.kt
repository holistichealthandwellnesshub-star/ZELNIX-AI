package com.zelnix.ai.domain.memory

import com.zelnix.ai.domain.model.DataResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryRulesTest {

    private fun ok(raw: String) = (MemoryRules.prepare(raw) as DataResult.Ok).value
    private fun failure(raw: String) = (MemoryRules.prepare(raw) as DataResult.Failed).message

    @Test
    fun flattenCollapsesAllWhitespaceAndControlCharacters() {
        assertEquals("a b c", MemoryRules.flatten("  a \n\n b\t c \r\n"))
        assertEquals("a b", MemoryRules.flatten("a\u0000\u0007b"))
        assertEquals("", MemoryRules.flatten(" \n\t "))
    }

    @Test
    fun aNormalNoteIsAcceptedAndFlattened() {
        assertEquals("I like green tea", ok("  I like\n green   tea "))
    }

    @Test
    fun blankIsRejected() {
        assertEquals("Write something to remember.", failure("   \n "))
        assertEquals("Write something to remember.", failure(""))
    }

    @Test
    fun theLengthLimitIsExactAndTheMessageGivesTheLength() {
        assertEquals("x".repeat(MemoryRules.MAX_LENGTH), ok("x".repeat(MemoryRules.MAX_LENGTH)))
        val message = failure("x".repeat(MemoryRules.MAX_LENGTH + 1))
        assertTrue(message.contains("${MemoryRules.MAX_LENGTH + 1}"))
    }

    @Test
    fun passwordsAndPinsAreRefused() {
        assertTrue(MemoryRules.looksSensitive("My password is hunter2"))
        assertTrue(MemoryRules.looksSensitive("my PIN: 4821"))
        assertTrue(MemoryRules.looksSensitive("passcode = open sesame"))
        assertTrue(MemoryRules.looksSensitive("The OTP was 123456"))
        assertTrue(failure("my password is hunter2").contains("does not save it"))
    }

    @Test
    fun apiKeyShapedTokensAreRefused() {
        assertTrue(MemoryRules.looksSensitive("key sk-proj-abc123def456ghi789jkl012mno345"))
        assertTrue(MemoryRules.looksSensitive("AIzaSyA1b2C3d4E5f6G7h8I9j0K1l2M3n4O5p6Q"))
    }

    @Test
    fun ordinaryTextIsNotMistakenForASecret() {
        assertFalse(MemoryRules.looksSensitive("I like password managers"))
        assertFalse(MemoryRules.looksSensitive("Pneumonoultramicroscopicsilicovolcanoconiosis is a long word"))
        assertFalse(MemoryRules.looksSensitive("Call mum on Sundays at 6"))
        assertFalse(MemoryRules.looksSensitive("मुझे चाय पसंद है"))
    }
}
