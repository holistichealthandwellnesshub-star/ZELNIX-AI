package com.zelnix.ai.domain.chat

import com.zelnix.ai.domain.ai.AiRouter
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.ai.AiError
import com.zelnix.ai.domain.model.ai.AiResult
import com.zelnix.ai.domain.model.ai.RoutedResponse
import com.zelnix.ai.domain.model.chat.ChatMessage
import com.zelnix.ai.domain.model.chat.ChatRole
import com.zelnix.ai.domain.model.chat.ChatTitles
import com.zelnix.ai.domain.nexora.IntentEngine
import com.zelnix.ai.domain.nexora.NexoraIntent
import com.zelnix.ai.domain.nexora.NexoraPrompts
import com.zelnix.ai.domain.repository.ChatRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first

/** What happened. Failures never create assistant messages. */
sealed interface ChatOutcome {
    /** A real reply was received and saved. Check [RoutedResponse.usedFallback] before showing it. */
    data class Replied(val chatId: Long, val routed: RoutedResponse) : ChatOutcome

    /** A real reply was received but could not be saved. Show it, and say it was not saved. */
    data class ReplyNotSaved(
        val chatId: Long,
        val routed: RoutedResponse,
        val message: String
    ) : ChatOutcome

    /** The provider call failed. The user's message is saved; offer Retry via [ChatEngine.regenerate]. */
    data class AiFailed(val chatId: Long, val error: AiError) : ChatOutcome

    data class StorageFailed(val message: String) : ChatOutcome

    /** Nothing was done, for example an empty message. */
    data class Rejected(val message: String) : ChatOutcome
}

/**
 * Connects chat storage, NEXORA intents, context trimming and the provider router.
 * [addons] can add text to the system prompt for each request, such as saved notes.
 */
class ChatEngine(
    private val chats: ChatRepository,
    private val router: AiRouter,
    private val intents: IntentEngine = IntentEngine(),
    private val maxContextTokens: Int = DEFAULT_MAX_CONTEXT_TOKENS,
    private val addons: PromptAddons? = null
) {

    /** Saves [text] as a user message (creating a chat when [chatId] is null) and requests a reply. */
    suspend fun send(chatId: Long?, text: String): ChatOutcome {
        val clean = text.trim()
        if (clean.isEmpty()) return ChatOutcome.Rejected("Type a message first.")

        val createdNow = chatId == null
        val id = chatId ?: when (val created = chats.createChat(ChatTitles.fromFirstMessage(clean))) {
            is DataResult.Ok -> created.value
            is DataResult.Failed -> return ChatOutcome.StorageFailed(created.message)
        }

        val added = chats.addMessage(id, ChatRole.USER, clean)
        if (added is DataResult.Failed) {
            if (createdNow) chats.deleteChat(id)
            return ChatOutcome.StorageFailed(added.message)
        }
        return regenerate(id)
    }

    /**
     * Retry when the last message is the user's, or regenerate when it is a reply.
     * An existing reply is replaced only after the new one has been saved.
     */
    suspend fun regenerate(chatId: Long): ChatOutcome {
        val history = loadHistory(chatId)
            ?: return ChatOutcome.StorageFailed("Could not read this chat.")
        val last = history.lastOrNull() ?: return ChatOutcome.Rejected("This chat has no messages.")

        return when (last.role) {
            ChatRole.USER -> reply(chatId, history, replacing = null)
            ChatRole.ASSISTANT -> {
                val context = history.dropLast(1)
                if (context.lastOrNull()?.role != ChatRole.USER) {
                    ChatOutcome.Rejected("There is no question to answer again.")
                } else {
                    reply(chatId, context, replacing = last)
                }
            }
        }
    }

    private suspend fun reply(
        chatId: Long,
        context: List<ChatMessage>,
        replacing: ChatMessage?
    ): ChatOutcome {
        val userText = context.last().content
        val intent = intents.classify(userText)
        val aiMessages = ContextWindow.build(context, maxContextTokens)
        val system = composeSystemPrompt(chatId, intent, userText)

        return when (val result = router.send(aiMessages, system)) {
            is AiResult.Failure -> ChatOutcome.AiFailed(chatId, result.error)
            is AiResult.Success -> {
                val routed = result.value
                val saved = chats.addMessage(
                    chatId = chatId,
                    role = ChatRole.ASSISTANT,
                    content = routed.response.text,
                    provider = routed.response.provider,
                    model = routed.response.model
                )
                when (saved) {
                    is DataResult.Failed -> ChatOutcome.ReplyNotSaved(chatId, routed, saved.message)
                    is DataResult.Ok -> {
                        // If deleting the old reply fails, both replies stay. Nothing is lost.
                        if (replacing != null) chats.deleteMessage(replacing.id)
                        ChatOutcome.Replied(chatId, routed)
                    }
                }
            }
        }
    }

    private suspend fun composeSystemPrompt(chatId: Long, intent: NexoraIntent, userText: String): String {
        val base = NexoraPrompts.systemPrompt(intent)
        val extra = try {
            addons?.build(chatId, userText)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        return if (extra.isNullOrBlank()) base else base + "\n\n" + extra
    }

    private suspend fun loadHistory(chatId: Long): List<ChatMessage>? = try {
        chats.observeMessages(chatId).first()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    companion object {
        const val DEFAULT_MAX_CONTEXT_TOKENS = 6000
    }
}
