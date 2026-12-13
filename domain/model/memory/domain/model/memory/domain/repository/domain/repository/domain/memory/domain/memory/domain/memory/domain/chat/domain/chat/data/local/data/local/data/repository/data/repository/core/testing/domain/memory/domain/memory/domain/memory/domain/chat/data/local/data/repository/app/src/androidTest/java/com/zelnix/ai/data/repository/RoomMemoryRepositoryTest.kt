package com.zelnix.ai.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.zelnix.ai.data.local.ChatEntity
import com.zelnix.ai.data.local.ZelnixDatabase
import com.zelnix.ai.domain.memory.MemoryRules
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.memory.MemoryCategory
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.domain.profile.ActiveProfileStore
import com.zelnix.ai.domain.profile.ProfileManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RoomMemoryRepositoryTest {

    private lateinit var db: ZelnixDatabase
    private lateinit var profiles: ProfileManager
    private lateinit var repo: RoomMemoryRepository
    private var clock = 0L

    private class MemoryProfileStore : ActiveProfileStore {
        var saved = ProfileId.OWNER
        override suspend fun read(): ProfileId = saved
        override suspend fun write(profile: ProfileId): DataResult<Unit> {
            saved = profile
            return DataResult.Ok(Unit)
        }
    }

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ZelnixDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        profiles = ProfileManager(
            MemoryProfileStore(),
            RoomProfileDataCleaner(db),
            CoroutineScope(Dispatchers.Unconfined)
        )
        repo = RoomMemoryRepository(db.memoryDao(), db.chatDao(), profiles) { ++clock }
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun add(text: String, chatId: Long? = null) =
        repo.add(MemoryCategory.PERSONAL, text, chatId)

    private suspend fun contents() = repo.observe("").first().map { it.content }

    @Test
    fun notesAreStoredListedNewestFirstAndSearchable() = runBlocking<Unit> {
        assertTrue(add("Likes green tea") is DataResult.Ok)
        assertTrue(add("Works at 100% capacity") is DataResult.Ok)

        assertEquals(listOf("Works at 100% capacity", "Likes green tea"), contents())
        assertEquals(listOf("Works at 100% capacity"), repo.observe("100%").first().map { it.content })
    }

    @Test
    fun duplicatesAreRefusedIgnoringCase() = runBlocking<Unit> {
        add("Likes tea")
        assertTrue(add("LIKES TEA") is DataResult.Failed)
        assertEquals(1, contents().size)
    }

    @Test
    fun theLimitIsEnforced() = runBlocking<Unit> {
        repeat(MemoryRules.MAX_COUNT) { assertTrue(add("note $it") is DataResult.Ok) }
        assertTrue(add("one more") is DataResult.Failed)
        assertEquals(MemoryRules.MAX_COUNT, contents().size)
    }

    @Test
    fun aSessionNoteNeedsARealChatOfTheActiveProfile() = runBlocking<Unit> {
        val ownerChat = db.chatDao().insertChat(
            ChatEntity(title = "mine", createdAt = 1, updatedAt = 1, profileId = "OWNER")
        )
        val guestChat = db.chatDao().insertChat(
            ChatEntity(title = "theirs", createdAt = 1, updatedAt = 1, profileId = "GUEST")
        )

        assertTrue(add("for my chat", ownerChat) is DataResult.Ok)
        assertTrue(add("for a guest chat", guestChat) is DataResult.Failed)
        assertTrue(add("for nothing", 99_999) is DataResult.Failed)
    }

    @Test
    fun forPromptGivesGeneralNotesPlusTheThisChatsSessionNotes() = runBlocking<Unit> {
        val chatA = db.chatDao().insertChat(ChatEntity(title = "a", createdAt = 1, updatedAt = 1, profileId = "OWNER"))
        val chatB = db.chatDao().insertChat(ChatEntity(title = "b", createdAt = 1, updatedAt = 1, profileId = "OWNER"))
        add("general")
        add("only A", chatA)
        add("only B", chatB)

        assertEquals(setOf("general", "only A"), repo.forPrompt(chatA).map { it.content }.toSet())
    }

    @Test
    fun updateAndDeleteReportMissingNotes() = runBlocking<Unit> {
        val id = (add("old") as DataResult.Ok).value

        assertTrue(repo.update(id, MemoryCategory.TASK, "new") is DataResult.Ok)
        assertEquals("new", repo.observe("").first().single().content)
        assertEquals(MemoryCategory.TASK, repo.observe("").first().single().category)

        assertTrue(repo.update(99_999, MemoryCategory.TASK, "x") is DataResult.Failed)
        assertTrue(repo.delete(id) is DataResult.Ok)
        assertTrue(repo.delete(id) is DataResult.Failed)
    }

    @Test
    fun guestAndOwnerNotesAreKeptApartAndGuestNotesVanishAfterTheSession() = runBlocking<Unit> {
        add("owner note")

        assertTrue(profiles.enterGuest() is DataResult.Ok)
        assertTrue(contents().isEmpty())
        add("guest note")
        assertEquals(listOf("guest note"), contents())

        assertTrue(profiles.exitGuest() is DataResult.Ok)
        assertEquals(listOf("owner note"), contents())
        assertEquals(0, db.memoryDao().count("GUEST"))
    }

    @Test
    fun deleteAllOnlyClearsTheActiveProfile() = runBlocking<Unit> {
        add("owner note")
        profiles.enterGuest()
        add("guest note")

        assertTrue(repo.deleteAll() is DataResult.Ok)
        assertTrue(contents().isEmpty())
        assertEquals(1, db.memoryDao().count("OWNER"))
    }
}
