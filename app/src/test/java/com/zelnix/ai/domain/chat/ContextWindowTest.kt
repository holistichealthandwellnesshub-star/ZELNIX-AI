package com.zelnix.ai.domain.chat

import com.zelnix.ai.domain.model.ai.AiRole
import com.zelnix.ai.domain.model.chat.ChatMessage
import com.zelnix.ai.domain.model.chat.ChatRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContextWindowTest {

    private fun msg(id: Long, role: ChatRole, text: String) =
        ChatMessage(id = id, chatId = 1, role = role, content = text, createdAt = id)

    private val thirty = "x".repeat(30) // estimated at 14 tokens

    @Test
    fun estimateIsApproximateAndIncludesOverhead() {
        assertEquals(14, ContextWindow.estimateTokens(thirty))
        assertEquals(ContextWindow.MESSAGE_OVERHEAD_TOKENS, ContextWindow.estimateTokens(""))
    }

    @Test
    fun emptyHistoryGivesNothing() {
        assertTrue(ContextWindow.build(emptyList(), 100).isEmpty())
    }

    @Test
    fun keepsEverythingWhenItFitsAndMapsRoles() {
        val result = ContextWindow.build(
            listOf(msg(1, ChatRole.USER, "a"), msg(2, ChatRole.ASSISTANT, "b"), msg(3, ChatRole.USER, "c")),
            1000
        )
        assertEquals(listOf(AiRole.USER, AiRole.ASSISTANT, AiRole.USER), result.map { it.role })
        assertEquals(listOf("a", "b", "c"), result.map { it.content })
    }

    @Test
    fun dropsOldestFirstAndNeverStartsWithAnAssistantMessage() {
        val history = listOf(
            msg(1, ChatRole.USER, thirty),
            msg(2, ChatRole.ASSISTANT, thirty),
            msg(3, ChatRole.USER, thirty)
        )
        val result = ContextWindow.build(history, 30)
        assertEquals(1, result.size)
        assertEquals(AiRole.USER, result.single().role)
    }

    @Test
    fun alwaysKeepsTheNewestMessageEvenIfItIsTooBig() {
        val result = ContextWindow.build(listOf(msg(1, ChatRole.USER, "y".repeat(3000))), 10)
        assertEquals(1, result.size)
    }

    @Test
    fun mergesConsecutiveMessagesFromTheSameRole() {
        val result = ContextWindow.build(
            listOf(msg(1, ChatRole.USER, "first"), msg(2, ChatRole.USER, "second")),
            1000
        )
        assertEquals(1, result.size)
        assertEquals("first\n\nsecond", result.single().content)
    }
}
