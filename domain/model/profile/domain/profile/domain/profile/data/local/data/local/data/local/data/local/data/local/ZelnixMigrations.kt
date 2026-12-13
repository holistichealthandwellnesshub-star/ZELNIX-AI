package com.zelnix.ai.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object ZelnixMigrations {

    /**
     * Version 1 to 2: chats get a profile (existing chats become Owner chats) and the memories
     * table is added. The column is added with ALTER TABLE so no table is dropped, because dropping
     * `chats` would cascade-delete every message.
     */
    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `chats` ADD COLUMN `profileId` TEXT NOT NULL DEFAULT 'OWNER'")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_chats_profileId` ON `chats` (`profileId`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `memories` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`profileId` TEXT NOT NULL, " +
                    "`category` TEXT NOT NULL, " +
                    "`content` TEXT NOT NULL, " +
                    "`chatId` INTEGER, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`chatId`) REFERENCES `chats`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_memories_profileId` ON `memories` (`profileId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_memories_chatId` ON `memories` (`chatId`)")
        }
    }

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2)
}
