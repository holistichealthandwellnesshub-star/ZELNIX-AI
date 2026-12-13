package com.zelnix.ai.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class MemoryDaoTest {

    private lateinit var db: ZelnixDatabase
    private lateinit var dao: MemoryDao

    private val owner = "OWNER"
    private val guest = "GUEST"

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ZelnixDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.memoryDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun memory(
        content: String,
        at: Long,
        profile: String = owner,
        chatId: Long? = null,
        category: String = "PERSONAL"
    ) = MemoryEntity(
        profileId = profile, category = category, content = content,
        chatId = chatId, createdAt = at, updatedAt = at
    )

    private suspend fun newChat(profile: String = owner): Long =
        db.chatDao().insertChat(ChatEntity(title = "c", createdAt = 1, updatedAt = 1, profileId = profile))

    @Test
    fun memoriesAreOrderedByMostRecentUpdate() = runBlocking<Unit> {
        dao.insert(memory("old", 1))
        dao.insert(memory("new", 5))
        assertEquals(listOf("new", "old"), dao.observeAll(owner).first().map { it.content })
    }

    @Test
    fun otherProfilesAreInvisible() = runBlocking<Unit> {
        dao.insert(memory("mine", 1, owner))
        dao.insert(memory("theirs", 2, guest))
        assertEquals(listOf("mine"), dao.observeAll(owner).first().map { it.content })
        assertEquals(1, dao.count(owner))
        assertEquals(1, dao.count(guest))
    }

    @Test
    fun searchIsLiteralAndStaysInsideTheProfile() = runBlocking<Unit> {
        dao.insert(memory("I like 100% cotton", 1))
        dao.insert(memory("I like wool", 2))
        dao.insert(memory("100% secret", 3, guest))
        val found = dao.search(owner, LikeEscape.escape("100%")).first()
        assertEquals(listOf("I like 100% cotton"), found.map { it.content })
    }

    @Test
    fun updateAndDeleteOnlyWorkInsideTheProfile() = runBlocking<Unit> {
        val id = dao.insert(memory("keep", 1, guest))
        assertEquals(0, dao.update(id, owner, "hijacked", "PERSONAL", 9))
        assertEquals(0, dao.delete(id, owner))
        assertEquals("keep", dao.observeAll(guest).first().single().content)

        assertEquals(1, dao.update(id, guest, "changed", "TASK", 9))
        val updated = dao.observeAll(guest).first().single()
        assertEquals("changed", updated.content)
        assertEquals("TASK", updated.category)
        assertEquals(1, dao.delete(id, guest))
    }

    @Test
    fun deleteAllOnlyAffectsTheGivenProfile() = runBlocking<Unit> {
        dao.insert(memory("mine", 1, owner))
        dao.insert(memory("theirs", 2, guest))
        dao.deleteAll(guest)
        assertEquals(1, dao.count(owner))
        assertEquals(0, dao.count(guest))
    }

    @Test
    fun forPromptReturnsGeneralMemoriesAndOnlyThisChatsSessionMemories() = runBlocking<Unit> {
        val chatA = newChat()
        val chatB = newChat()
        dao.insert(memory("general", 1))
        dao.insert(memory("session A", 2, chatId = chatA))
        dao.insert(memory("session B", 3, chatId = chatB))
        dao.insert(memory("guest general", 4, guest))

        val forA = dao.forPrompt(owner, chatA).map { it.content }.toSet()

        assertEquals(setOf("general", "session A"), forA)
    }

    @Test
    fun sessionMemoriesAreDeletedWithTheirChat() = runBlocking<Unit> {
        val chat = newChat()
        dao.insert(memory("general", 1))
        dao.insert(memory("session", 2, chatId = chat))

        db.chatDao().deleteChat(chat, owner)

        assertEquals(listOf("general"), dao.observeAll(owner).first().map { it.content })
    }
}
