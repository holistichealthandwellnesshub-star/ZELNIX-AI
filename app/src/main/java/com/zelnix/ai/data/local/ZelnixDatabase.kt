package com.zelnix.ai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * App database. Version 3 adds profile ownership while preserving existing chats and memories.
 */
@Database(
    entities = [ChatEntity::class, MessageEntity::class, MemoryEntity::class],
    version = 3,
    exportSchema = true
)
abstract class ZelnixDatabase : RoomDatabase() {

    abstract fun chatDao(): ChatDao
    abstract fun memoryDao(): MemoryDao

    companion object {
        const val NAME = "zelnix.db"

        // Version 1 -> 2: add saved memories. This is the migration already shipped by the
        // previous Phase 1-4 build and must remain unchanged for installed databases.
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

        // Version 2 -> 3: scope existing chats to Owner. The column check also safely handles
        // interim test builds that may already have added profileId while still reporting v2.
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val columns = mutableSetOf<String>()
                db.query("PRAGMA table_info(chats)").use { cursor ->
                    val nameColumn = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameColumn >= 0) columns += cursor.getString(nameColumn)
                    }
                }
                if ("profileId" !in columns) {
                    db.execSQL("ALTER TABLE chats ADD COLUMN profileId TEXT NOT NULL DEFAULT 'OWNER'")
                }
                db.execSQL("CREATE INDEX IF NOT EXISTS index_chats_profileId ON chats(profileId)")
            }
        }

        fun build(context: Context): ZelnixDatabase =
            Room.databaseBuilder(context.applicationContext, ZelnixDatabase::class.java, NAME)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}
