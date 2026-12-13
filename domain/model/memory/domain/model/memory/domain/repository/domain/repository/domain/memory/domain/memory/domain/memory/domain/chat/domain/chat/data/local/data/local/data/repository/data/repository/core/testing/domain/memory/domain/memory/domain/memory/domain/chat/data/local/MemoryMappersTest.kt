package com.zelnix.ai.data.local

import com.zelnix.ai.domain.model.memory.MemoryCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryMappersTest {

    private fun row(category: String, chatId: Long? = null) = MemoryEntity(
        id = 5, profileId = "OWNER", category = category, content = "Likes tea",
        chatId = chatId, createdAt = 10, updatedAt = 20
    )

    @Test
    fun allFieldsAreMapped() {
        val item = row("TASK", chatId = 3).toDomain()!!
        assertEquals(5L, item.id)
        assertEquals(MemoryCategory.TASK, item.category)
        assertEquals("Likes tea", item.content)
        assertEquals(3L, item.chatId)
        assertEquals(10L, item.createdAt)
        assertEquals(20L, item.updatedAt)
        assertTrue(item.isSession)
    }

    @Test
    fun aNoteWithoutAChatIsNotASessionNote() {
        assertEquals(false, row("PERSONAL").toDomain()!!.isSession)
    }

    @Test
    fun anUnknownCategoryIsSkippedInsteadOfCrashing() {
        assertNull(row("SECRETS").toDomain())
        assertNull(row("").toDomain())
    }
}
