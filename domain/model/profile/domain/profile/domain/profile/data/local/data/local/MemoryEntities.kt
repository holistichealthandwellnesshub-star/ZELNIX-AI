package com.zelnix.ai.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One thing the user asked the assistant to remember. [category] is a category name.
 * A non-null [chatId] makes it a session memory that lives only as long as that chat.
 */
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
