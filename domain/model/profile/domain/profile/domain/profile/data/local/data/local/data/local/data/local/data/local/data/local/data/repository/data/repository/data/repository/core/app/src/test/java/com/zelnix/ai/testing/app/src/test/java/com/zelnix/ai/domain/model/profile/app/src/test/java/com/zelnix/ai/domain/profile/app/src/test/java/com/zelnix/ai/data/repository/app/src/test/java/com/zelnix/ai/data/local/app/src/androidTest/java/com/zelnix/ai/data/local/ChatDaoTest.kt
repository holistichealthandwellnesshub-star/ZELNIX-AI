package com.zelnix.ai.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class ChatDaoTest {

    private lateinit var db: ZelnixDatabase
    private lateinit var dao: ChatDao

    private val owner = "OWNER"
    private val guest = "GUEST"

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

    private fun chat(title: String, updatedAt: Long, profile: String = owner) =
        ChatEntity(title = title, createdAt = updatedAt, updatedAt = updatedAt, profileId = profile)

    private fun message(chatId: Long, content: String, at: Long) =
        MessageEntity(chatId = chatId, role = "USER", content = content, createdAt = at)

    @Test
    fun chatsAreOrderedByMostRecentActivity() = runBlocking<Unit> {
        dao.insertChat(chat("old", 1))
        dao.insertChat(chat("new", 5))
        assertEquals(listOf("new", "old"), dao.observeChats(owner).first().map { it.title })
    }

    @Test
    fun addMessageMovesChatToTop() = runBlocking<Unit> {
        val first = dao.insertChat(chat("first", 1))
        dao.insertChat(chat("second", 2))
        dao.addMessage(message(first, "hello", 10), owner)
        assertEquals("first", dao.observeChats(owner).first().first().title)
    }

    @Test
    fun messagesComeBackInOrder() = runBlocking<Unit> {
        val id = dao.insertChat(chat("c", 1))
        dao.addMessage(message(id, "two", 2), owner)
        dao.addMessage(message(id, "one", 1), owner)
        assertEquals(listOf("one", "two"), dao.getMessages(id, owner).map { it.content })
    }

    @Test
    fun deletingAChatDeletesItsMessages() = runBlocking<Unit> {
        val id = dao.insertChat(chat("c", 1))
        dao.addMessage(message(id, "x", 2), owner)
        dao.deleteChat(id, owner)
        assertEquals(0, dao.getMessages(id, owner).size)
    }

    @Test
    fun searchMatchesTitleAndMessageText() = runBlocking<Unit> {
        dao.insertChat(chat("Holiday plans", 1))
        val work = dao.insertChat(chat("Work", 2))
        dao.addMessage(message(work, "remember the holiday budget", 3), owner)
        dao.insertChat(chat("Other", 4))
        val found = dao.searchChats(owner, "holiday").first().map { it.title }.toSet()
        assertEquals(setOf("Holiday plans", "Work"), found)
    }

    @Test
    fun searchTreatsPercentLiterally() = runBlocking<Unit> {
        dao.insertChat(chat("100% done", 1))
        dao.insertChat(chat("plain", 2))
        val found = dao.searchChats(owner, LikeEscape.escape("100%")).first()
        assertEquals(listOf("100% done"), found.map { it.title })
    }

    @Test
    fun renameReportsWhetherARowChanged() = runBlocking<Unit> {
        val id = dao.insertChat(chat("a", 1))
        assertEquals(1, dao.renameChat(id, "b", 2, owner))
        assertEquals(0, dao.renameChat(9999, "b", 2, owner))
        assertEquals("b", dao.getChat(id, owner)?.title)
    }

    @Test
    fun aMessageForAMissingChatIsRejectedAndNothingIsWritten() = runBlocking<Unit> {
        assertNull(dao.addMessage(message(chatId = 12345, content = "orphan", at = 1), owner))
        assertEquals(0, dao.getMessages(12345, owner).size)
    }

    @Test
    fun chatsOfOtherProfilesAreInvisible() = runBlocking<Unit> {
        dao.insertChat(chat("mine", 1, owner))
        dao.insertChat(chat("theirs", 2, guest))
        assertEquals(listOf("mine"), dao.observeChats(owner).first().map { it.title })
        assertEquals(listOf("theirs"), dao.observeChats(guest).first().map { it.title })
    }

    @Test
    fun searchStaysInsideTheProfile() = runBlocking<Unit> {
        dao.insertChat(chat("secret plan", 1, owner))
        dao.insertChat(chat("public plan", 2, guest))
        assertEquals(listOf("public plan"), dao.searchChats(guest, "plan").first().map { it.title })
    }

    @Test
    fun aChatOfAnotherProfileCannotBeReadRenamedOrDeleted() = runBlocking<Unit> {
        val id = dao.insertChat(chat("guest chat", 1, guest))
        assertNull(dao.getChat(id, owner))
        assertEquals(0, dao.renameChat(id, "hijacked", 5, owner))
        assertEquals(0, dao.deleteChat(id, owner))
        assertNotNull(dao.getChat(id, guest))
        assertEquals("guest chat", dao.getChat(id, guest)?.title)
    }

    @Test
    fun messagesCannotBeReadAddedOrDeletedAcrossProfiles() = runBlocking<Unit> {
        val id = dao.insertChat(chat("guest chat", 1, guest))
        val messageId = dao.addMessage(message(id, "hello", 2), guest)!!

        assertEquals(0, dao.observeMessages(id, owner).first().size)
        assertEquals(0, dao.getMessages(id, owner).size)
        assertNull(dao.addMessage(message(id, "intruder", 3), owner))
        assertEquals(0, dao.deleteMessage(messageId, owner))
        assertEquals(1, dao.getMessages(id, guest).size)
    }

    @Test
    fun deleteAllOnlyAffectsTheGivenProfile() = runBlocking<Unit> {
        dao.insertChat(chat("mine", 1, owner))
        dao.insertChat(chat("theirs", 2, guest))
        dao.deleteAllChats(guest)
        assertEquals(listOf("mine"), dao.observeChats(owner).first().map { it.title })
        assertEquals(0, dao.observeChats(guest).first().size)
    }
}
