package com.zelnix.ai.data.local

import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.chat.ChatRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatMappersTest {

    private fun row(role: String, provider: String? = null, model: String? = null) = MessageEntity(
        id = 7, chatId = 3, role = role, content = "hi", createdAt = 99, provider = provider, model = model
    )

    @Test
    fun chatEntityMapsAllFields() {
        val chat = ChatEntity(id = 4, title = "T", createdAt = 1, updatedAt = 2, profileId = "OWNER").toDomain()
        assertEquals(4L, chat.id)
        assertEquals("T", chat.title)
        assertEquals(1L, chat.createdAt)
        assertEquals(2L, chat.updatedAt)
    }

    @Test
    fun assistantMessageKeepsProviderAndModel() {
        val message = row("ASSISTANT", "GEMINI", "gemini-x").toDomain()!!
        assertEquals(ChatRole.ASSISTANT, message.role)
        assertEquals(AiProviderId.GEMINI, message.provider)
        assertEquals("gemini-x", message.model)
        assertEquals(3L, message.chatId)
    }

    @Test
    fun userMessageHasNoProvider() {
        val message = row("USER").toDomain()!!
        assertEquals(ChatRole.USER, message.role)
        assertNull(message.provider)
    }

    @Test
    fun unknownRoleIsSkipped() {
        assertNull(row("SYSTEM").toDomain())
        assertNull(row("garbage").toDomain())
    }

    @Test
    fun unknownProviderBecomesNullInsteadOfCrashing() {
        assertNull(row("ASSISTANT", "NOT_A_PROVIDER").toDomain()!!.provider)
    }
}
