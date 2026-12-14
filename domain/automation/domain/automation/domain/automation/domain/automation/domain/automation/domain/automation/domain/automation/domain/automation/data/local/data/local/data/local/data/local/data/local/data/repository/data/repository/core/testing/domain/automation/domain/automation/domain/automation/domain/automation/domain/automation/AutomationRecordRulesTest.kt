package com.zelnix.ai.domain.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationRecordRulesTest {

    @Test
    fun messagesAreFlattenedAndLimited() {
        assertEquals("Opened Maps", AutomationRecordRules.clip(" Opened\n  Maps "))
        assertEquals(AutomationRecordRules.MAX_MESSAGE, AutomationRecordRules.clip("x".repeat(500)).length)
    }

    @Test
    fun anEmojiIsNeverCutInHalf() {
        val text = "a".repeat(AutomationRecordRules.MAX_MESSAGE - 1) + "😀" + "tail"
        val clipped = AutomationRecordRules.clip(text)
        assertFalse(clipped.last().isHighSurrogate())
        assertTrue(clipped.length <= AutomationRecordRules.MAX_MESSAGE)
    }

    @Test
    fun blankBecomesAPlaceholder() {
        assertEquals("(no details)", AutomationRecordRules.clip("  \n "))
    }

    @Test
    fun outcomeLookup() {
        assertEquals(AutomationOutcome.BLOCKED, AutomationOutcome.fromName("BLOCKED"))
        assertNull(AutomationOutcome.fromName("blocked"))
        assertNull(AutomationOutcome.fromName(null))
    }
}
