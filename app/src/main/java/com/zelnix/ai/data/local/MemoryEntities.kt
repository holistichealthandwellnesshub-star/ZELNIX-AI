package com.zelnix.ai.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A saved memory; a non-null chatId scopes it to one conversation. */
@Entity(
    tableName = "memories",
    foreignKeys = [
        ForeignKey(
            entity = ChatEntity::class,
            parentColumns = ["id"],
            childColumns = ["chatId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index("chatId")]
)
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: String,
    val category: String,
    val content: String,
    val chatId: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)
