package com.zelnix.ai.data.local

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class ChatDaoTest {

    private lateinit var db: ZelnixDatabase
    private lateinit var dao: ChatDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ZelnixDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.chatDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun chat(title: String, updatedAt: Long) =
        ChatEntity(title = title, createdAt = updatedAt, updatedAt = updatedAt)

    private fun message(chatId: Long, content: String, at: Long) = MessageEntity(
        chatId = chatId, role = "USER", content = content, createdAt = at
    )

    @Test
    fun chatsAreOrderedByMostRecentActivity() = runBlocking {
        dao.insertChat(chat("old", 1))
        dao.insertChat(chat("new", 5))
        assertEquals(listOf("new", "old"), dao.observeChats().first().map { it.title })
    }

    @Test
    fun addMessageMovesChatToTop() = runBlocking {
        val first = dao.insertChat(chat("first", 1))
        dao.insertChat(chat("second", 2))
        dao.addMessage(message(first, "hello", 10))
        assertEquals("first", dao.observeChats().first().first().title)
    }

    @Test
    fun messagesComeBackInOrder() = runBlocking {
        val id = dao.insertChat(chat("c", 1))
        dao.addMessage(message(id, "two", 2))
        dao.addMessage(message(id, "one", 1))
        assertEquals(listOf("one", "two"), dao.getMessages(id).map { it.content })
    }

    @Test
    fun deletingAChatDeletesItsMessages() = runBlocking {
        val id = dao.insertChat(chat("c", 1))
        dao.addMessage(message(id, "x", 2))
        dao.deleteChat(id)
        assertEquals(0, dao.getMessages(id).size)
    }

    @Test
    fun searchMatchesTitleAndMessageText() = runBlocking {
        val a = dao.insertChat(chat("Holiday plans", 1))
        val b = dao.insertChat(chat("Work", 2))
        dao.addMessage(message(b, "remember the holiday budget", 3))
        dao.insertChat(chat("Other", 4))
        val found = dao.searchChats("holiday").first().map { it.title }.toSet()
        assertEquals(setOf("Holiday plans", "Work"), found)
        assertEquals(1L, a.coerceAtMost(1L))
    }

    @Test
    fun searchTreatsPercentLiterally() = runBlocking {
        dao.insertChat(chat("100% done", 1))
        dao.insertChat(chat("plain", 2))
        val found = dao.searchChats(LikeEscape.escape("100%")).first()
        assertEquals(listOf("100% done"), found.map { it.title })
    }

    @Test
    fun renameReportsWhetherARowChanged() = runBlocking {
        val id = dao.insertChat(chat("a", 1))
        assertEquals(1, dao.renameChat(id, "b", 2))
        assertEquals(0, dao.renameChat(9999, "b", 2))
        assertEquals("b", dao.getChat(id)?.title)
    }

    @Test
    fun messageForMissingChatIsRejected() = runBlocking {
        try {
            dao.addMessage(message(chatId = 12345, content = "orphan", at = 1))
            fail("Expected a foreign key failure")
        } catch (e: SQLiteConstraintException) {
            // expected
        }
    }
}
