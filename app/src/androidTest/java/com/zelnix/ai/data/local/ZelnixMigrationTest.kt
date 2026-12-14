package com.zelnix.ai.data.local

import android.content.Context
import android.content.ContentValues
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ZelnixMigrationTest {

    @Test
    fun versionOneChatHistoryMigratesToOwnerWithoutLosingMessages() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(ZelnixDatabase.NAME)

        val legacy = context.openOrCreateDatabase(ZelnixDatabase.NAME, Context.MODE_PRIVATE, null)
        legacy.execSQL(
            """
            CREATE TABLE chats (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
        legacy.execSQL(
            """
            CREATE TABLE messages (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                chatId INTEGER NOT NULL,
                role TEXT NOT NULL,
                content TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                provider TEXT,
                model TEXT,
                FOREIGN KEY(chatId) REFERENCES chats(id)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        legacy.execSQL("CREATE INDEX index_messages_chatId ON messages(chatId)")

        val chat = ContentValues().apply {
            put("title", "Existing conversation")
            put("createdAt", 10L)
            put("updatedAt", 20L)
        }
        val chatId = legacy.insertOrThrow("chats", null, chat)
        val message = ContentValues().apply {
            put("chatId", chatId)
            put("role", "USER")
            put("content", "Keep this message")
            put("createdAt", 15L)
        }
        legacy.insertOrThrow("messages", null, message)
        legacy.version = 1
        legacy.close()

        val migrated = ZelnixDatabase.build(context)
        try {
            val ownerChat = migrated.chatDao().getChatForProfile(chatId, "OWNER")
            val guestChat = migrated.chatDao().getChatForProfile(chatId, "GUEST")
            assertNotNull(ownerChat)
            assertNull(guestChat)
            assertEquals("Existing conversation", ownerChat?.title)
            assertEquals("Keep this message", migrated.chatDao().getMessages(chatId).single().content)
            assertEquals(0, migrated.memoryDao().count("OWNER"))
        } finally {
            migrated.close()
            context.deleteDatabase(ZelnixDatabase.NAME)
        }
    }
}
