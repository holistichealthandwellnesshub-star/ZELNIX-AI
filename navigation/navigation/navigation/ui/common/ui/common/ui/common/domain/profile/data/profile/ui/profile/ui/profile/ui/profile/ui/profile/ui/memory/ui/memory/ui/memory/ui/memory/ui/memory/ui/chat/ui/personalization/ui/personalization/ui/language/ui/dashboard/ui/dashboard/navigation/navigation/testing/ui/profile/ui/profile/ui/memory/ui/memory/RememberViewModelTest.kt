package com.zelnix.ai.ui.memory

import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.domain.memory.MemoryManager
import com.zelnix.ai.domain.memory.MemoryRules
import com.zelnix.ai.domain.model.memory.MemoryCategory
import com.zelnix.ai.testing.FakeMemoryRepository
import com.zelnix.ai.testing.FakeMemorySettingsRepository
import com.zelnix.ai.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RememberViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repo = FakeMemoryRepository()
    private val settings = FakeMemorySettingsRepository()
    private val vm = RememberViewModel(MemoryManager(repo, settings))

    @Test
    fun startingPrefillsAFlattenedCopyOfTheMessage() {
        vm.start("  I like\n green   tea ", chatId = 4)
        val state = vm.uiState.value
        assertTrue(state.open)
        assertEquals("I like green tea", state.text)
        assertTrue(state.canBeSessionOnly)
        assertFalse(state.shortened)
        assertFalse(state.sessionOnly)
    }

    @Test
    fun aLongMessageIsShortenedAndTheUserIsTold() {
        vm.start("x".repeat(MemoryRules.MAX_LENGTH + 50), chatId = null)
        val state = vm.uiState.value
        assertEquals(MemoryRules.MAX_LENGTH, state.text.length)
        assertTrue(state.shortened)
    }

    @Test
    fun anEmojiIsNeverCutInHalf() {
        vm.start("a".repeat(MemoryRules.MAX_LENGTH - 1) + "😀" + "tail", chatId = null)
        assertFalse(vm.uiState.value.text.last().isHighSurrogate())
    }

    @Test
    fun withMemoryOffNothingOpensAndTheUserIsTold() {
        kotlinx.coroutines.runBlocking { settings.setEnabled(false) }
        vm.start("Likes tea", chatId = 1)
        val state = vm.uiState.value
        assertFalse(state.open)
        assertEquals(MemoryManager.OFF_MESSAGE, state.notice?.text)
        assertEquals(MessageKind.WARNING, state.notice?.kind)
    }

    @Test
    fun aGeneralNoteIsSavedWithoutAChat() {
        vm.start("Likes tea", chatId = 4)
        vm.setCategory(MemoryCategory.PREFERENCE)
        vm.save()

        val saved = repo.items.single()
        assertEquals(MemoryCategory.PREFERENCE, saved.category)
        assertNull(saved.chatId)
        assertFalse(vm.uiState.value.open)
        assertEquals("Saved to memory.", vm.uiState.value.notice?.text)
    }

    @Test
    fun aSessionNoteIsTiedToItsChat() {
        vm.start("Only for this chat", chatId = 4)
        vm.setSessionOnly(true)
        vm.save()

        assertEquals(4L, repo.items.single().chatId)
        assertEquals("Saved for this chat.", vm.uiState.value.notice?.text)
    }

    @Test
    fun thisChatOnlyIsNotPossibleBeforeAChatExists() {
        vm.start("Likes tea", chatId = null)
        assertFalse(vm.uiState.value.canBeSessionOnly)

        vm.setSessionOnly(true)

        assertFalse(vm.uiState.value.sessionOnly)
    }

    @Test
    fun aRefusedNoteKeepsTheFormOpenWithTheReason() {
        vm.start("my password is hunter2", chatId = 1)
        vm.save()

        val state = vm.uiState.value
        assertTrue(state.open)
        assertTrue(state.error!!.contains("does not save it"))
        assertTrue(repo.items.isEmpty())
    }

    @Test
    fun editingBeforeSavingClearsTheError() {
        vm.start("my password is hunter2", chatId = 1)
        vm.save()
        vm.setText("Likes tea")
        assertNull(vm.uiState.value.error)
        vm.save()
        assertEquals("Likes tea", repo.items.single().content)
    }

    @Test
    fun cancellingSavesNothingAndNoticesCanBeConsumed() {
        vm.start("Likes tea", chatId = 1)
        vm.dismiss()
        assertFalse(vm.uiState.value.open)
        assertTrue(repo.items.isEmpty())

        vm.start("Likes tea", chatId = 1)
        vm.save()
        assertEquals("Saved to memory.", vm.uiState.value.notice?.text)
        vm.consumeNotice()
        assertNull(vm.uiState.value.notice)
    }
}
