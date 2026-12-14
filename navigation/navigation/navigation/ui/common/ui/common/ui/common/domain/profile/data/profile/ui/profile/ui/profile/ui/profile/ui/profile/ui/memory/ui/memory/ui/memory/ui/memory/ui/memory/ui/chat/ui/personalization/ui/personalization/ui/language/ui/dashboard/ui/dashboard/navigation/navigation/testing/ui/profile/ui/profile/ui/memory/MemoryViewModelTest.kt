package com.zelnix.ai.ui.memory

import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.domain.memory.MemoryManager
import com.zelnix.ai.domain.model.memory.MemoryCategory
import com.zelnix.ai.testing.FakeMemoryRepository
import com.zelnix.ai.testing.FakeMemorySettingsRepository
import com.zelnix.ai.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MemoryViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repo = FakeMemoryRepository()
    private val settings = FakeMemorySettingsRepository()
    private val manager = MemoryManager(repo, settings)

    private fun vm() = MemoryViewModel(manager)

    private fun MemoryViewModel.addNote(text: String) {
        openAdd()
        setEditorText(text)
        saveEditor()
    }

    @Test
    fun startsEmptyAndLoaded() {
        val state = vm().uiState.value
        assertTrue(state.items.isEmpty())
        assertEquals(0, state.total)
        assertTrue(state.enabled)
        assertFalse(state.loading)
        assertFalse(state.loadFailed)
        assertNull(state.editor)
    }

    @Test
    fun addingANoteListsItAndClosesTheForm() {
        val vm = vm()
        vm.addNote("  Likes\n green tea ")

        val state = vm.uiState.value
        assertEquals(listOf("Likes green tea"), state.items.map { it.content })
        assertEquals(1, state.total)
        assertNull(state.editor)
        assertEquals(MessageKind.SUCCESS, state.message?.kind)
    }

    @Test
    fun theChosenCategoryIsSaved() {
        val vm = vm()
        vm.openAdd()
        vm.setEditorCategory(MemoryCategory.TASK)
        vm.setEditorText("Finish the report")
        vm.saveEditor()
        assertEquals(MemoryCategory.TASK, vm.uiState.value.items.single().category)
    }

    @Test
    fun anInvalidNoteKeepsTheFormOpenWithAnError() {
        val vm = vm()
        vm.addNote("my password is hunter2")

        val state = vm.uiState.value
        assertNotNull(state.editor)
        assertTrue(state.editor!!.error!!.contains("does not save it"))
        assertTrue(state.items.isEmpty())
    }

    @Test
    fun typingClearsAnOldFormError() {
        val vm = vm()
        vm.addNote("my password is hunter2")
        vm.setEditorText("Likes tea")
        assertNull(vm.uiState.value.editor?.error)
    }

    @Test
    fun editingStartsFromTheSavedNoteAndUpdatesIt() {
        val vm = vm()
        vm.addNote("Likes tea")
        val item = vm.uiState.value.items.single()

        vm.openEdit(item)
        assertEquals("Likes tea", vm.uiState.value.editor?.text)
        assertEquals(false, vm.uiState.value.editor?.isNew)

        vm.setEditorText("Likes coffee")
        vm.setEditorCategory(MemoryCategory.PREFERENCE)
        vm.saveEditor()

        val updated = vm.uiState.value.items.single()
        assertEquals("Likes coffee", updated.content)
        assertEquals(MemoryCategory.PREFERENCE, updated.category)
        assertNull(vm.uiState.value.editor)
    }

    @Test
    fun closingTheFormSavesNothing() {
        val vm = vm()
        vm.openAdd()
        vm.setEditorText("Draft")
        vm.closeEditor()
        assertNull(vm.uiState.value.editor)
        assertTrue(repo.items.isEmpty())
    }

    @Test
    fun searchNarrowsTheListButTheCountStaysTheSame() {
        val vm = vm()
        vm.addNote("Likes green tea")
        vm.addNote("Works on Kotlin")

        vm.setQuery("kotlin")

        val state = vm.uiState.value
        assertEquals(listOf("Works on Kotlin"), state.items.map { it.content })
        assertEquals(2, state.total)
        assertEquals("kotlin", state.query)
    }

    @Test
    fun deletingOneNoteAndClearingAll() {
        val vm = vm()
        vm.addNote("one")
        vm.addNote("two")
        val first = vm.uiState.value.items.last()

        vm.delete(first.id)
        assertEquals(1, vm.uiState.value.items.size)
        assertEquals(MessageKind.SUCCESS, vm.uiState.value.message?.kind)

        vm.deleteAll()
        assertTrue(vm.uiState.value.items.isEmpty())
        assertEquals(0, vm.uiState.value.total)
    }

    @Test
    fun deletingAMissingNoteShowsAnError() {
        val vm = vm()
        vm.delete(999)
        assertEquals(MessageKind.ERROR, vm.uiState.value.message?.kind)
    }

    @Test
    fun turningMemoryOffBlocksAddingButKeepsNotesManageable() {
        val vm = vm()
        vm.addNote("Likes tea")

        vm.setEnabled(false)
        assertFalse(vm.uiState.value.enabled)

        vm.openAdd()
        assertNull(vm.uiState.value.editor)
        assertEquals(MessageKind.WARNING, vm.uiState.value.message?.kind)
        assertEquals(1, vm.uiState.value.items.size)

        val item = vm.uiState.value.items.single()
        vm.openEdit(item)
        vm.setEditorText("Likes coffee")
        vm.saveEditor()
        assertEquals("Likes coffee", vm.uiState.value.items.single().content)

        vm.setEnabled(true)
        assertTrue(vm.uiState.value.enabled)
    }

    @Test
    fun aStorageFailureShowsOnTheFormAndSavesNothing() {
        val vm = vm()
        repo.failWrites = true
        vm.addNote("Likes tea")
        assertEquals("storage down", vm.uiState.value.editor?.error)
        assertTrue(repo.items.isEmpty())
    }

    @Test
    fun messagesCanBeDismissed() {
        val vm = vm()
        vm.addNote("Likes tea")
        vm.dismissMessage()
        assertNull(vm.uiState.value.message)
    }
}
