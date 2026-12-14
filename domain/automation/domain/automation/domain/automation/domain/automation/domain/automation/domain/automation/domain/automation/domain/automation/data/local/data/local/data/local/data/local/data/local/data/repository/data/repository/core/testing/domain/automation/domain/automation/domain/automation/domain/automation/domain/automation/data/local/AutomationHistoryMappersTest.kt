package com.zelnix.ai.data.local

import com.zelnix.ai.domain.automation.AutomationOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutomationHistoryMappersTest {

    private fun row(outcome: String) = AutomationHistoryEntity(
        id = 4, profileId = "OWNER", actionId = "open_app", title = "Open app",
        outcome = outcome, message = "Opened Maps", createdAt = 99
    )

    @Test
    fun allFieldsAreMapped() {
        val record = row("SUCCEEDED").toDomain()!!
        assertEquals(4L, record.id)
        assertEquals("open_app", record.actionId)
        assertEquals("Open app", record.title)
        assertEquals(AutomationOutcome.SUCCEEDED, record.outcome)
        assertEquals("Opened Maps", record.message)
        assertEquals(99L, record.createdAt)
    }

    @Test
    fun anUnknownOutcomeIsSkippedInsteadOfCrashing() {
        assertNull(row("EXPLODED").toDomain())
        assertNull(row("").toDomain())
    }
}
