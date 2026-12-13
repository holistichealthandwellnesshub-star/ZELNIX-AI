package com.zelnix.ai.testing

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.ai.AiMessage
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiRequest
import com.zelnix.ai.domain.model.ai.AiResponse
import com.zelnix.ai.domain.model.ai.AiResult
import com.zelnix.ai.domain.model.ai.AiSettings
import com.zelnix.ai.domain.model.chat.ChatMessage
import com.zelnix.ai.domain.model.chat.ChatRole
import com.zelnix.ai.domain.model.chat.ChatSession
import com.zelnix.ai.domain.repository.AiProviderClient
import com.zelnix.ai.domain.repository.AiSettingsRepository
import com.zelnix.ai.domain.repository.ChatRepository
import com.zelnix.ai.domain.repository.SecretStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Deterministic provider fake shared by JVM tests. */
class FakeAiClient(
    override val id: AiProviderId,
    initialResult: AiResult<AiResponse>
) : AiProviderClient {
    var result: AiResult<AiResponse> = initialResult
    var calls: Int = 0
        private set
    var lastRequest: AiRequest? = null
        private set
    var lastKey: String? = null
        private set
    var listedModels: List<String> = listOf("model-a")

    override suspend fun generate(apiKey: String, request: AiRequest): AiResult<AiResponse> {
        calls += 1
        lastKey = apiKey
        lastRequest = request
        return result
    }

    override suspend fun listModels(apiKey: String): AiResult<List<String>> {
        lastKey = apiKey
        return AiResult.Success(listedModels)
    }
}

fun okResponse(
    text: String,
    provider: AiProviderId,
    model: String = provider.suggestedModel
): AiResult<AiResponse> =
    AiResult.Success(AiResponse(text = text, provider = provider, model = model))

class FakeSecretStore(initial: Map<String, String> = emptyMap()) : SecretStore {
    val map: MutableMap<String, String> = initial.toMutableMap()

    override fun put(key: String, value: String): Boolean {
        map[key] = value
        return true
    }

    override fun get(key: String): String? = map[key]
    override fun has(key: String): Boolean = map.containsKey(key)
    override fun delete(key: String) {
        map.remove(key)
    }
}

class FakeSettingsRepository(initial: AiSettings = AiSettings()) : AiSettingsRepository {
    private val state = MutableStateFlow(initial)
    override val settings: Flow<AiSettings> = state

    override suspend fun setSelectedProvider(provider: AiProviderId): DataResult<Unit> {
        state.value = state.value.copy(selectedProvider = provider)
        return DataResult.Ok(Unit)
    }

    override suspend fun setModel(provider: AiProviderId, model: String): DataResult<Unit> {
        val models = state.value.models.toMutableMap()
        if (model.isBlank()) models.remove(provider) else models[provider] = model
        state.value = state.value.copy(models = models)
        return DataResult.Ok(Unit)
    }

    override suspend fun setFallbackEnabled(enabled: Boolean): DataResult<Unit> {
        state.value = state.value.copy(fallbackEnabled = enabled)
        return DataResult.Ok(Unit)
    }
}

class FakeChatRepository : ChatRepository {
    private val chats = MutableStateFlow<List<ChatSession>>(emptyList())
    private val messages = MutableStateFlow<Map<Long, List<ChatMessage>>>(emptyMap())
    private var nextChatId = 1L
    private var nextMessageId = 1L
    private var clock = 1_000L

    var failAllWrites: Boolean = false
    var failWritesForRole: ChatRole? = null
    val chatCount: Int get() = chats.value.size

    fun messagesOf(chatId: Long): List<ChatMessage> = messages.value[chatId].orEmpty()

    override fun observeChats(query: String): Flow<List<ChatSession>> =
        chats.map { list ->
            if (query.isBlank()) list
            else list.filter { session ->
                session.title.contains(query, ignoreCase = true) ||
                    messagesOf(session.id).any { it.content.contains(query, ignoreCase = true) }
            }
        }

    override fun observeMessages(chatId: Long): Flow<List<ChatMessage>> =
        messages.map { it[chatId].orEmpty() }

    override suspend fun getChat(chatId: Long): ChatSession? =
        chats.value.firstOrNull { it.id == chatId }

    override suspend fun createChat(title: String?): DataResult<Long> {
        if (failAllWrites) return DataResult.Failed("Test storage failure")
        val id = nextChatId++
        val now = clock++
        chats.value = listOf(
            ChatSession(id, title?.takeIf { it.isNotBlank() } ?: "New chat", now, now)
        ) + chats.value
        messages.value = messages.value + (id to emptyList())
        return DataResult.Ok(id)
    }

    override suspend fun addMessage(
        chatId: Long,
        role: ChatRole,
        content: String,
        provider: AiProviderId?,
        model: String?
    ): DataResult<Long> {
        if (failAllWrites || failWritesForRole == role) {
            return DataResult.Failed("Test storage failure")
        }
        if (getChat(chatId) == null) return DataResult.Failed("Chat not found")
        val id = nextMessageId++
        val message = ChatMessage(
            id = id,
            chatId = chatId,
            role = role,
            content = content,
            createdAt = clock++,
            provider = provider,
            model = model
        )
        messages.value = messages.value + (chatId to (messagesOf(chatId) + message))
        chats.value = chats.value.map {
            if (it.id == chatId) it.copy(updatedAt = clock++) else it
        }.sortedByDescending { it.updatedAt }
        return DataResult.Ok(id)
    }

    override suspend fun renameChat(chatId: Long, title: String): DataResult<Unit> {
        if (failAllWrites) return DataResult.Failed("Test storage failure")
        if (getChat(chatId) == null) return DataResult.Failed("Chat not found")
        chats.value = chats.value.map {
            if (it.id == chatId) it.copy(title = title, updatedAt = clock++) else it
        }
        return DataResult.Ok(Unit)
    }

    override suspend fun deleteChat(chatId: Long): DataResult<Unit> {
        if (failAllWrites) return DataResult.Failed("Test storage failure")
        chats.value = chats.value.filterNot { it.id == chatId }
        messages.value = messages.value - chatId
        return DataResult.Ok(Unit)
    }

    override suspend fun deleteMessage(messageId: Long): DataResult<Unit> {
        if (failAllWrites) return DataResult.Failed("Test storage failure")
        messages.value = messages.value.mapValues { (_, list) ->
            list.filterNot { it.id == messageId }
        }
        return DataResult.Ok(Unit)
    }

    override suspend fun deleteAllChats(): DataResult<Unit> {
        if (failAllWrites) return DataResult.Failed("Test storage failure")
        chats.value = emptyList()
        messages.value = emptyMap()
        return DataResult.Ok(Unit)
    }
}
