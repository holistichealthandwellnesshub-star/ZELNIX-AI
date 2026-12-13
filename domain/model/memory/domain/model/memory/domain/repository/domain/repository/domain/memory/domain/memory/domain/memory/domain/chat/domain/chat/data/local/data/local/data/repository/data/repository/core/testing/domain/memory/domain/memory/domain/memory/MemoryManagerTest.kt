package com.zelnix.ai.domain.memory

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.memory.MemoryCategory
import com.zelnix.ai.testing.FakeMemoryRepository
import com.zelnix.ai.testing.FakeMemorySettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryManagerTest {

    private val repo = FakeMemoryRepository()
    private val settings = FakeMemorySettingsRepository()
    private val manager = MemoryManager(repo, settings)

    private fun add(text: String, category: MemoryCategory = MemoryCategory.PERSONAL, chatId: Long? = null) =
        runBlocking { manager.add(category, text, chatId) }

    @Test
    fun aNoteIsCleanedBeforeItIsStored() {
        assertTrue(add("  Likes\n  green tea ") is DataResult.Ok)
        assertEquals("Likes green tea", repo.items.single().content)
    }

    @Test
    fun categoryAndChatArePassedThrough() {
        add("Working on the report", MemoryCategory.TASK, chatId = 9)
        val stored = repo.items.single()
        assertEquals(MemoryCategory.TASK, stored.category)
        assertEquals(9L, stored.chatId)
        assertTrue(stored.isSession)
    }

    @Test
    fun nothingIsSavedWhileMemoryIsOff() {
        runBlocking { settings.setEnabled(false) }
        val result = add("Likes tea")
        assertEquals(MemoryManager.OFF_MESSAGE, (result as DataResult.Failed).message)
        assertTrue(repo.adds.isEmpty())
    }

    @Test
    fun invalidNotesNeverReachTheRepository() {
        assertTrue(add("   ") is DataResult.Failed)
        assertTrue(add("x".repeat(MemoryRules.MAX_LENGTH + 1)) is DataResult.Failed)
        assertTrue(add("my password is hunter2") is DataResult.Failed)
        assertTrue(repo.adds.isEmpty())
    }

    @Test
    fun storageFailuresAreReported() {
        repo.failWrites = true
        assertTrue(add("Likes tea") is DataResult.Failed)
    }

    @Test
    fun editingAppliesTheSameRulesAndWorksWhileMemoryIsOff() {
        add("Likes tea")
        val id = repo.items.single().id
        runBlocking { settings.setEnabled(false) }

        assertTrue(runBlocking { manager.update(id, MemoryCategory.PREFERENCE, " Likes\ncoffee ") } is DataResult.Ok)
        assertEquals("Likes coffee", repo.items.single().content)
        assertEquals(MemoryCategory.PREFERENCE, repo.items.single().category)

        assertTrue(runBlocking { manager.update(id, MemoryCategory.PERSONAL, "my pin is 1234") } is DataResult.Failed)
        assertEquals("Likes coffee", repo.items.single().content)
    }

    @Test
    fun deletingWorksWhileMemoryIsOffAndMissingNotesAreReported() {
        add("Likes tea")
        val id = repo.items.single().id
        runBlocking { settings.setEnabled(false) }

        assertTrue(runBlocking { manager.delete(id) } is DataResult.Ok)
        assertTrue(repo.items.isEmpty())
        assertTrue(runBlocking { manager.delete(id) } is DataResult.Failed)
    }

    @Test
    fun deleteAllClearsEverything() {
        add("one")
        add("two")
        assertTrue(runBlocking { manager.deleteAll() } is DataResult.Ok)
        assertTrue(repo.items.isEmpty())
    }

    @Test
    fun theSwitchCanBeToggled() {
        assertTrue(runBlocking { manager.enabled.first() })
        runBlocking { manager.setEnabled(false) }
        assertEquals(false, runBlocking { manager.enabled.first() })
    }

    @Test
    fun theirPromptBlockIsNullWhenOffOrEmpty() {
        assertNull(runBlocking { manager.promptBlock(1) })

        add("Likes tea")
        assertTrue(runBlocking { manager.promptBlock(1) }!!.contains("Likes tea"))

        runBlocking { settings.setEnabled(false) }
        assertNull(runBlocking { manager.promptBlock(1) })
    }

    @Test
    fun sessionNotesAppearOnlyInTheirOwnChat() {
        add("General fact")
        add("Only for chat 5", chatId = 5)

        val forFive = runBlocking { manager.promptBlock(5) }!!
        val forSix = runBlocking { manager.promptBlock(6) }!!

        assertTrue(forFive.contains("General fact") && forFive.contains("Only for chat 5"))
        assertTrue(forSix.contains("General fact") && !forSix.contains("Only for chat 5"))
    }
}
