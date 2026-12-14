package com.zelnix.ai.domain.repository

import com.zelnix.ai.domain.model.DataResult
import kotlinx.coroutines.flow.Flow

/** The on/off switch for memory. It is separate for Owner and Guest. */
interface MemorySettingsRepository {
    /** True by default. Follows the active profile. */
    val enabled: Flow<Boolean>

    suspend fun setEnabled(enabled: Boolean): DataResult<Unit>
}
