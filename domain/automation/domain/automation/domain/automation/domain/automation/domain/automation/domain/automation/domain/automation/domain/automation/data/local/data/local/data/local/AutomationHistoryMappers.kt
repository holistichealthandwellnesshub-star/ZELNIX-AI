package com.zelnix.ai.data.local

import com.zelnix.ai.domain.automation.AutomationOutcome
import com.zelnix.ai.domain.automation.AutomationRecord

/** Returns null for a row with an unrecognised outcome, so a bad row is skipped, not shown wrongly. */
internal fun AutomationHistoryEntity.toDomain(): AutomationRecord? {
    val parsed = AutomationOutcome.fromName(outcome) ?: return null
    return AutomationRecord(
        id = id,
        actionId = actionId,
        title = title,
        outcome = parsed,
        message = message,
        createdAt = createdAt
    )
}
