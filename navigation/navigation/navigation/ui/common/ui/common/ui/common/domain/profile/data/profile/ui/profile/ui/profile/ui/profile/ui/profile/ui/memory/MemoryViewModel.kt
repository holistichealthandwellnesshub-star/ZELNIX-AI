package com.zelnix.ai.ui.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.core.UiMessage
import com.zelnix.ai.domain.memory.MemoryManager
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.memory.MemoryCategory
import com.zelnix.ai.domain.model.memory.MemoryItem
import com.zelnix.ai.zelnixApplication
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The add or edit form. [id] is null while adding a new note. */
data class MemoryEditor(
    val id: Long?,
    val category: MemoryCategory,
    val text: String,
    val error: String? = null
) {
    val isNew: Boolean get() = id == null
}

data class MemoryUiState(
    val query: String = "",
    val items: List<MemoryItem> = emptyList(),
    val total: Int = 0,
    val enabled: Boolean = true,
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val editor: MemoryEditor? = null,
    val message: UiMessage? = null
)

class MemoryViewModel(private val manager: MemoryManager) : ViewModel() {

    private data class Local(val editor: MemoryEditor? = null, val message: UiMessage? = null)
    private data class Loaded(val items: List<MemoryItem>, val failed: Boolean)

    private val query = MutableStateFlow("")
    private val local = MutableStateFlow(Local())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val loaded: Flow<Loaded> = query.flatMapLatest { q ->
        manager.observe(q)
            .map { Loaded(it, failed = false) }
            .catch { emit(Loaded(emptyList(), failed = true)) }
    }

    private val total: Flow<Int> = manager.observe("").map { it.size }.catch { emit(0) }

    private val enabled: Flow<Boolean> = manager.enabled.catch { emit(true) }

    val uiState: StateFlow<MemoryUiState> = combine(query, loaded, total, enabled, local) { q, l, t, e, loc ->
        MemoryUiState(
            query = q,
            items = l.items,
            total = t,
            enabled = e,
            loading = false,
            loadFailed = l.failed,
            editor = loc.editor,
            message = loc.message
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MemoryUiState())

    fun setQuery(text: String) {
        query.value = text
    }

    fun openAdd() {
        if (!uiState.value.enabled) {
            say(MemoryManager.OFF_MESSAGE, MessageKind.WARNING)
            return
        }
        local.update {
            it.copy(editor = MemoryEditor(null, MemoryCategory.PERSONAL, ""), message = null)
        }
    }

    fun openEdit(item: MemoryItem) {
        local.update {
            it.copy(editor = MemoryEditor(item.id, item.category, item.content), message = null)
        }
    }

    fun setEditorText(text: String) = editEditor { it.copy(text = text, error = null) }

    fun setEditorCategory(category: MemoryCategory) = editEditor { it.copy(category = category) }

    fun closeEditor() = local.update { it.copy(editor = null) }

    fun saveEditor() {
        val editor = local.value.editor ?: return
        viewModelScope.launch {
            val error: String? = if (editor.id == null) {
                (manager.add(editor.category, editor.text) as? DataResult.Failed)?.message
            } else {
                (manager.update(editor.id, editor.category, editor.text) as? DataResult.Failed)?.message
            }
            if (error == null) {
                local.update {
                    it.copy(
                        editor = null,
                        message = UiMessage(if (editor.isNew) "Note saved." else "Note updated.", MessageKind.SUCCESS)
                    )
                }
            } else {
                local.update { it.copy(editor = it.editor?.copy(error = error)) }
            }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            val error = (manager.delete(id) as? DataResult.Failed)?.message
            report(error, "Note deleted.")
        }
    }

    fun deleteAll() {
        viewModelScope.launch {
            val error = (manager.deleteAll() as? DataResult.Failed)?.message
            report(error, "All notes deleted.")
        }
    }

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val error = (manager.setEnabled(enabled) as? DataResult.Failed)?.message
            report(
                error,
                if (enabled) "Memory is on." else "Memory is off. Saved notes are kept but not sent."
            )
        }
    }

    fun dismissMessage() = local.update { it.copy(message = null) }

    private fun report(error: String?, success: String) {
        if (error == null) say(success, MessageKind.SUCCESS) else say(error, MessageKind.ERROR)
    }

    private fun say(text: String, kind: MessageKind) =
        local.update { it.copy(message = UiMessage(text, kind)) }

    private fun editEditor(change: (MemoryEditor) -> MemoryEditor) =
        local.update { it.copy(editor = it.editor?.let(change)) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { MemoryViewModel(zelnixApplication().container.memoryManager) }
        }
    }
}
