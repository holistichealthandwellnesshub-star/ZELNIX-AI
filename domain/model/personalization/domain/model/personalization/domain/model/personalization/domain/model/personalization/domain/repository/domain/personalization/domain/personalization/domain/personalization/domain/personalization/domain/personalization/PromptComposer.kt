package com.zelnix.ai.domain.personalization

import com.zelnix.ai.domain.chat.PromptAddons
import com.zelnix.ai.domain.memory.MemoryManager
import com.zelnix.ai.domain.repository.PersonalizationRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first

/**
 * Adds the user's personalization and saved notes to the system prompt of every request. If one of
 * the two cannot be loaded, the other is still used, and the chat never fails because of either.
 */
class PromptComposer(
    private val personalization: PersonalizationRepository,
    private val memory: MemoryManager
) : PromptAddons {

    override suspend fun build(chatId: Long, userText: String): String? {
        val preferences = safely {
            PersonalizationPrompt.build(
                personalization.settings.first(),
                LanguageDetector.detect(userText)
            )
        }
        val notes = safely { memory.promptBlock(chatId) }
        return listOfNotNull(preferences, notes).joinToString("\n\n").ifBlank { null }
    }

    private suspend fun <T> safely(block: suspend () -> T?): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}
