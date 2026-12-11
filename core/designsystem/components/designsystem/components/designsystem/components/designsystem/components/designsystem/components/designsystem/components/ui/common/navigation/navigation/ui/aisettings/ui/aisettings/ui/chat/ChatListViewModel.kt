package com.zelnix.ai.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.core.UiMessage
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.chat.ChatSession
import com.zelnix.ai.domain.repository.ChatRepository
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
import kotlinx.coroutines.launch

data class ChatListUiState(
    val query: String = "",
    val chats: List<ChatSession> = emptyList(),
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val message: UiMessage? = null
)

class ChatListViewModel(private val repository: ChatRepository) : ViewModel() {

    private data class Loaded(val chats: List<ChatSession>, val failed: Boolean)

    private val query = MutableStateFlow("")
    private val message = MutableStateFlow<UiMessage?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val loaded: Flow<Loaded> = query.flatMapLatest { q ->
        repository.observeChats(q)
            .map { Loaded(it, failed = false) }
            .catch { emit(Loaded(emptyList(), failed = true)) }
    }

    val uiState: StateFlow<ChatListUiState> = combine(query, loaded, message) { q, l, m ->
        ChatListUiState(query = q, chats = l.chats, loading = false, loadFailed = l.failed, message = m)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ChatListUiState())

    fun setQuery(text: String) {
        query.value = text
    }

    fun rename(chatId: Long, title: String) {
        viewModelScope.launch { report(repository.renameChat(chatId, title)) }
    }

    fun delete(chatId: Long) {
        viewModelScope.launch { report(repository.deleteChat(chatId)) }
    }

    fun deleteAll() {
        viewModelScope.launch { report(repository.deleteAllChats()) }
    }

    fun dismissMessage() {
        message.value = null
    }

    private fun report(result: DataResult<Unit>) {
        if (result is DataResult.Failed) {
            message.value = UiMessage(result.message, MessageKind.ERROR)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { ChatListViewModel(zelnixApplication().container.chatRepository) }
        }
    }
}
