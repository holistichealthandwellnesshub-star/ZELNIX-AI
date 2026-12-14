package com.zelnix.ai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * App database. Version 2 adds profile-scoped memories. Existing chat data is preserved.
 */
@Database(
    entities = [ChatEntity::class, MessageEntity::class, MemoryEntity::class],
    version = 2,
    exportSchema = true
)
abstract class ZelnixDatabase : RoomDatabase() {

    abstract fun chatDao(): ChatDao
    abstract fun memoryDao(): MemoryDao

    companion object {
        const val NAME = "zelnix.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS memories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        profileId TEXT NOT NULL,
                        category TEXT NOT NULL,
                        content TEXT NOT NULL,
                        chatId INTEGER,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        FOREIGN KEY(chatId) REFERENCES chats(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_memories_profileId ON memories(profileId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_memories_chatId ON memories(chatId)")
            }
        }

        fun build(context: Context): ZelnixDatabase =
            Room.databaseBuilder(context.applicationContext, ZelnixDatabase::class.java, NAME)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
