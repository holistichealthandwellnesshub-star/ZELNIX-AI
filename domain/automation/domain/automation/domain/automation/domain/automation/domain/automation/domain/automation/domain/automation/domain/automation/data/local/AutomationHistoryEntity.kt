package com.zelnix.ai.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One finished or declined action. [outcome] is an outcome name. */
@Entity(tableName = "automation_history", indices = [Index("profileId")])
data class AutomationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: String,
    val actionId: String,
    val title: String,
    val outcome: String,
    val message: String,
    val createdAt: Long
)
