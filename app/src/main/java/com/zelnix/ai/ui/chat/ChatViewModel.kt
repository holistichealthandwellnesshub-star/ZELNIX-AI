package com.zelnix.ai.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.core.UiMessage
import com.zelnix.ai.domain.ai.AiRouter
import com.zelnix.ai.domain.chat.ChatEngine
import com.zelnix.ai.domain.chat.ChatOutcome
import com.zelnix.ai.domain.model.ai.AiError
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.RoutedResponse
import com.zelnix.ai.domain.model.chat.ChatMessage
import com.zelnix.ai.domain.model.chat.ChatRole
import com.zelnix.ai.domain.model.chat.ChatTitles
import com.zelnix.ai.domain.repository.AiSettingsRepository
import com.zelnix.ai.domain.repository.ChatRepository
import com.zelnix.ai.zelnixApplication
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A real reply that could not be saved. Shown once, clearly marked as unsaved. */
data class UnsavedReply(val text: String, val provider: AiProviderId, val model: String)

data class ChatUiState(
    val chatId: Long? = null,
    val title: String = ChatTitles.DEFAULT,
    val messages: List<ChatMessage> = emptyList(),
    val loadFailed: Boolean = false,
    val draft: String = "",
    val sending: Boolean = false,
    val error: AiError? = null,
    val notice: UiMessage? = null,
    val unsavedReply: UnsavedReply? = null,
    val activeProvider: String? = null,
    val providerReady: Boolean? = null
) {
    /** The last message is the user's and has no reply, so Try again makes sense. */
    val awaitingReply: Boolean
        get() = !sending && messages.lastOrNull()?.role == ChatRole.USER
}

class ChatViewModel(
    initialChatId: Long?,
    private val chats: ChatRepository,
    private val engine: ChatEngine,
    private val router: AiRouter,
    private val settings: AiSettingsRepository
) : ViewModel() {

    private data class MessagesLoad(val messages: List<ChatMessage>, val failed: Boolean)

    private val chatIdFlow = MutableStateFlow(initialChatId)
    private val local = MutableStateFlow(ChatUiState())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val messagesFlow: Flow<MessagesLoad> = chatIdFlow.flatMapLatest { id ->
        if (id == null) {
            flowOf(MessagesLoad(emptyList(), failed = false))
        } else {
            chats.observeMessages(id)
                .map { MessagesLoad(it, failed = false) }
                .catch { emit(MessagesLoad(emptyList(), failed = true)) }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val titleFlow: Flow<String?> = chatIdFlow.mapLatest { id ->
        if (id == null) null else chats.getChat(id)?.title
    }

    val uiState: StateFlow<ChatUiState> =
        combine(chatIdFlow, messagesFlow, titleFlow, local) { id, loaded, title, l ->
            l.copy(
                chatId = id,
                messages = loaded.messages,
                loadFailed = loaded.failed,
                title = title ?: ChatTitles.DEFAULT
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, ChatUiState(chatId = initialChatId))

    init {
        refreshProvider()
    }

    fun setDraft(text: String) = local.update { it.copy(draft = text) }

    fun dismissNotice() = local.update { it.copy(notice = null) }

    /** Sends the draft. The draft is restored if the message could not even be saved. */
    fun send() {
        val current = local.value
        val text = current.draft.trim()
        if (current.sending || text.isEmpty()) return
        beginRequest(clearDraft = true)
        viewModelScope.launch {
            try {
                handle(engine.send(chatIdFlow.value, text), restoreDraft = text)
            } finally {
                local.update { it.copy(sending = false) }
            }
        }
    }

    /** Retries an unanswered message, or replaces the last reply. */
    fun regenerate() {
        val id = chatIdFlow.value ?: return
        if (local.value.sending) return
        beginRequest(clearDraft = false)
        viewModelScope.launch {
            try {
                handle(engine.regenerate(id), restoreDraft = null)
            } finally {
                local.update { it.copy(sending = false) }
            }
        }
    }

    /** Re-reads which provider is selected and whether it has a key. Call when the screen resumes. */
    fun refreshProvider() {
        viewModelScope.launch {
            val current = try {
                settings.settings.first()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return@launch
            }
            val ready = current.selectedProvider in router.configuredProviders()
            local.update {
                it.copy(
                    activeProvider = "${current.selectedProvider.displayName} · " +
                        current.modelFor(current.selectedProvider),
                    providerReady = ready
                )
            }
        }
    }

    private fun beginRequest(clearDraft: Boolean) {
        local.update {
            it.copy(
                draft = if (clearDraft) "" else it.draft,
                sending = true,
                error = null,
                notice = null,
                unsavedReply = null
            )
        }
    }

    private fun handle(outcome: ChatOutcome, restoreDraft: String?) {
        when (outcome) {
            is ChatOutcome.Replied -> {
                chatIdFlow.value = outcome.chatId
                local.update { it.copy(error = null, notice = fallbackNotice(outcome.routed)) }
            }
            is ChatOutcome.ReplyNotSaved -> {
                chatIdFlow.value = outcome.chatId
                local.update {
                    it.copy(
                        unsavedReply = UnsavedReply(
                            text = outcome.routed.response.text,
                            provider = outcome.routed.response.provider,
                            model = outcome.routed.response.model
                        ),
                        notice = UiMessage(
                            "This reply could not be saved (${outcome.message}). " +
                                "Copy it now if you need it.",
                            MessageKind.WARNING
                        )
                    )
                }
            }
            is ChatOutcome.AiFailed -> {
                chatIdFlow.value = outcome.chatId
                local.update { it.copy(error = outcome.error) }
                refreshProvider()
            }
            is ChatOutcome.StorageFailed -> restore(outcome.message, MessageKind.ERROR, restoreDraft)
            is ChatOutcome.Rejected -> restore(outcome.message, MessageKind.WARNING, restoreDraft)
        }
    }

    private fun restore(message: String, kind: MessageKind, draft: String?) {
        local.update {
            it.copy(
                notice = UiMessage(message, kind),
                draft = if (it.draft.isEmpty()) draft.orEmpty() else it.draft
            )
        }
    }

    private fun fallbackNotice(routed: RoutedResponse): UiMessage? {
        val from = routed.fellBackFrom ?: return null
        val reason = routed.primaryError?.userMessage.orEmpty()
        return UiMessage(
            "Answered by ${routed.response.provider.displayName} (${routed.response.model}) " +
                "because ${from.displayName} failed. $reason Your message was sent to both providers.",
            MessageKind.WARNING
        )
    }

    companion object {
        fun factory(chatId: Long?): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val c = zelnixApplication().container
                ChatViewModel(chatId, c.chatRepository, c.chatEngine, c.aiRouter, c.aiSettingsRepository)
            }
        }
    }
}
