package com.zelnix.ai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * App database, version 3. The schema is exported to app/schemas/ so every change needs a
 * reviewed migration. There is deliberately no destructive fallback.
 */
@Database(
    entities = [
        ChatEntity::class,
        MessageEntity::class,
        MemoryEntity::class,
        AutomationHistoryEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class ZelnixDatabase : RoomDatabase() {

    abstract fun chatDao(): ChatDao

    abstract fun memoryDao(): MemoryDao

    abstract fun automationHistoryDao(): AutomationHistoryDao

    companion object {
        const val NAME = "zelnix.db"

        fun build(context: Context): ZelnixDatabase =
            Room.databaseBuilder(context.applicationContext, ZelnixDatabase::class.java, NAME)
                .addMigrations(*ZelnixMigrations.ALL)
                .build()
    }
}
