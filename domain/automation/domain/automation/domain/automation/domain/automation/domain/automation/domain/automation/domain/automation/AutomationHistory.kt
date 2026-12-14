package com.zelnix.ai.domain.automation

import com.zelnix.ai.domain.memory.MemoryRules
import com.zelnix.ai.domain.model.DataResult
import kotlinx.coroutines.flow.Flow

enum class AutomationOutcome {
    SUCCEEDED,
    FAILED,
    CANCELLED,

    /** Stopped before running, for example by a failed or missing authentication. */
    BLOCKED;

    companion object {
        fun fromName(name: String?): AutomationOutcome? = entries.firstOrNull { it.name == name }
    }
}

data class AutomationRecord(
    val id: Long,
    val actionId: String,
    val title: String,
    val outcome: AutomationOutcome,
    val message: String,
    val createdAt: Long
)

object AutomationRecordRules {
    const val MAX_MESSAGE = 200
    const val MAX_TITLE = 80
    const val MAX_KEPT = 200

    /** One line of at most [MAX_MESSAGE] characters, never cut inside an emoji. Blank becomes a placeholder. */
    fun clip(text: String): String {
        val flat = MemoryRules.flatten(text)
        if (flat.isEmpty()) return "(no details)"
        var cut = flat.take(MAX_MESSAGE)
        if (cut.length < flat.length && cut.last().isHighSurrogate()) cut = cut.dropLast(1)
        return cut.trimEnd()
    }
}

/** History of the active profile. The newest entry comes first. */
interface AutomationHistoryRepository {
    fun observe(): Flow<List<AutomationRecord>>

    suspend fun add(
        actionId: String,
        title: String,
        outcome: AutomationOutcome,
        message: String
    ): DataResult<Unit>

    suspend fun clear(): DataResult<Unit>
}
