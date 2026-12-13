package com.zelnix.ai.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        ZelnixDatabase::class.java
    )

    private val testDb = "migration-test"

    @Test
    fun migrating1To2KeepsChatsAndMessagesAndAssignsThemToTheOwner() {
        helper.createDatabase(testDb, 1).apply {
            execSQL("INSERT INTO chats (id, title, createdAt, updatedAt) VALUES (1, 'Old chat', 1, 2)")
            execSQL(
                "INSERT INTO messages (id, chatId, role, content, createdAt) " +
                    "VALUES (1, 1, 'USER', 'hi', 3)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(testDb, 2, true, ZelnixMigrations.MIGRATION_1_2)

        db.query("SELECT profileId, title FROM chats WHERE id = 1").use {
            assertTrue(it.moveToFirst())
            assertEquals("OWNER", it.getString(0))
            assertEquals("Old chat", it.getString(1))
        }
        db.query("SELECT COUNT(*) FROM messages").use {
            assertTrue(it.moveToFirst())
            assertEquals(1, it.getInt(0))
        }
    }

    @Test
    fun theMemoriesTableExistsAndWorksAfterTheMigration() {
        helper.createDatabase(testDb, 1).close()

        val db = helper.runMigrationsAndValidate(testDb, 2, true, ZelnixMigrations.MIGRATION_1_2)

        db.execSQL(
            "INSERT INTO memories (profileId, category, content, chatId, createdAt, updatedAt) " +
                "VALUES ('OWNER', 'PERSONAL', 'likes tea', NULL, 1, 1)"
        )
        db.query("SELECT COUNT(*) FROM memories").use {
            assertTrue(it.moveToFirst())
            assertEquals(1, it.getInt(0))
        }
    }
}
