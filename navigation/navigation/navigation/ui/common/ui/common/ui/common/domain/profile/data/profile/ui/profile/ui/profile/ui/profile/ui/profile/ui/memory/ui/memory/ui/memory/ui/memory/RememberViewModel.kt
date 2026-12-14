package com.zelnix.ai.ui.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.core.UiMessage
import com.zelnix.ai.domain.memory.MemoryManager
import com.zelnix.ai.domain.memory.MemoryRules
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.memory.MemoryCategory
import com.zelnix.ai.zelnixApplication
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RememberUiState(
    val open: Boolean = false,
    val text: String = "",
    val category: MemoryCategory = MemoryCategory.PERSONAL,
    val sessionOnly: Boolean = false,
    val canBeSessionOnly: Boolean = false,
    val shortened: Boolean = false,
    val error: String? = null,
    val notice: UiMessage? = null
)

/** The "Remember this" action on a chat message. Saves only after the user confirms. */
class RememberViewModel(private val manager: MemoryManager) : ViewModel() {

    private val _state = MutableStateFlow(RememberUiState())
    val uiState: StateFlow<RememberUiState> = _state.asStateFlow()

    private var chatId: Long? = null

    /** Opens the form with [text] prefilled. [chatId] is the chat it came from, or null if none exists yet. */
    fun start(text: String, chatId: Long?) {
        viewModelScope.launch {
            val on = try {
                manager.enabled.first()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                true
            }
            if (!on) {
                _state.update { it.copy(notice = UiMessage(MemoryManager.OFF_MESSAGE, MessageKind.WARNING)) }
                return@launch
            }
            this@RememberViewModel.chatId = chatId
            val flat = MemoryRules.flatten(text)
            var cut = flat.take(MemoryRules.MAX_LENGTH)
            if (cut.length < flat.length && cut.last().isHighSurrogate()) cut = cut.dropLast(1)
            cut = cut.trimEnd()
            _state.value = RememberUiState(
                open = true,
                text = cut,
                canBeSessionOnly = chatId != null,
                shortened = cut.length < flat.length
            )
        }
    }

    fun setText(text: String) = _state.update { it.copy(text = text, error = null) }

    fun setCategory(category: MemoryCategory) = _state.update { it.copy(category = category) }

    fun setSessionOnly(sessionOnly: Boolean) = _state.update {
        if (sessionOnly && !it.canBeSessionOnly) it else it.copy(sessionOnly = sessionOnly)
    }

    fun save() {
        val current = _state.value
        viewModelScope.launch {
            val result = manager.add(
                current.category,
                current.text,
                if (current.sessionOnly) chatId else null
            )
            when (result) {
                is DataResult.Ok -> _state.value = RememberUiState(
                    notice = UiMessage(
                        if (current.sessionOnly) "Saved for this chat." else "Saved to memory.",
                        MessageKind.SUCCESS
                    )
                )
                is DataResult.Failed -> _state.update { it.copy(error = result.message) }
            }
        }
    }

    fun dismiss() = _state.update { it.copy(open = false, error = null) }

    fun consumeNotice() = _state.update { it.copy(notice = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { RememberViewModel(zelnixApplication().container.memoryManager) }
        }
    }
}
