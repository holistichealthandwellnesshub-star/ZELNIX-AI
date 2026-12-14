package com.zelnix.ai.domain.personalization

import com.zelnix.ai.domain.memory.MemoryManager
import com.zelnix.ai.domain.memory.MemoryPrompt
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.memory.MemoryCategory
import com.zelnix.ai.domain.model.personalization.AnswerMode
import com.zelnix.ai.domain.model.personalization.Personality
import com.zelnix.ai.domain.repository.MemorySettingsRepository
import com.zelnix.ai.testing.FakeMemoryRepository
import com.zelnix.ai.testing.FakeMemorySettingsRepository
import com.zelnix.ai.testing.FakePersonalizationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptComposerTest {

    private val personalization = FakePersonalizationRepository()
    private val memoryRepo = FakeMemoryRepository()
    private val memorySettings = FakeMemorySettingsRepository()
    private val memory = MemoryManager(memoryRepo, memorySettings)
    private val composer = PromptComposer(personalization, memory)

    private fun build(text: String = "What is Kotlin", chatId: Long = 1) =
        runBlocking { composer.build(chatId, text) }

    private fun saveNote(text: String) {
        runBlocking { memory.add(MemoryCategory.PERSONAL, text) }
    }

    @Test
    fun nothingConfiguredAndNothingSavedAddsNothing() {
        assertNull(build())
    }

    @Test
    fun personalizationComesBeforeSavedNotes() {
        runBlocking { personalization.setPersonality(Personality.FRIENDLY) }
        saveNote("Likes green tea")

        val text = build()!!

        assertTrue(text.contains(PersonalizationPrompt.INTRO))
        assertTrue(text.contains("Likes green tea"))
        assertTrue(text.indexOf(PersonalizationPrompt.INTRO) < text.indexOf(MemoryPrompt.OPEN_TAG))
        assertTrue(text.contains("\n\n" + MemoryPrompt.INTRO))
    }

    @Test
    fun savedNotesAloneAreStillSent() {
        saveNote("Likes green tea")
        val text = build()!!
        assertTrue(text.startsWith(MemoryPrompt.INTRO))
        assertFalse(text.contains(PersonalizationPrompt.INTRO))
    }

    @Test
    fun theLanguageOfTheLatestMessageIsDetected() {
        val hindi = build("आज मौसम कैसा है")!!
        assertTrue(hindi.contains("Devanagari"))

        assertNull(build("What is the weather today"))
    }

    @Test
    fun turningMemoryOffRemovesTheNotesButKeepsPersonalization() {
        runBlocking { personalization.setAnswerMode(AnswerMode.SHORT) }
        saveNote("Likes green tea")
        runBlocking { memorySettings.setEnabled(false) }

        val text = build()!!

        assertTrue(text.contains(AnswerMode.SHORT.guidance!!))
        assertFalse(text.contains("Likes green tea"))
    }

    @Test
    fun personalizationFailingToLoadStillSendsTheNotes() {
        saveNote("Likes green tea")
        personalization.failReads = true

        val text = build()!!

        assertTrue(text.contains("Likes green tea"))
        assertFalse(text.contains(PersonalizationPrompt.INTRO))
    }

    @Test
    fun memoryFailingToLoadStillSendsPersonalization() {
        runBlocking { personalization.setPersonality(Personality.SERIOUS) }
        val brokenSettings = object : MemorySettingsRepository {
            override val enabled: Flow<Boolean> = flow { throw IllegalStateException("boom") }
            override suspend fun setEnabled(enabled: Boolean): DataResult<Unit> = DataResult.Ok(Unit)
        }
        val broken = PromptComposer(personalization, MemoryManager(memoryRepo, brokenSettings))

        val text = runBlocking { broken.build(1, "What is Kotlin") }!!

        assertTrue(text.contains(Personality.SERIOUS.guidance!!))
    }

    @Test
    fun bothFailingMeansNoAddonAndNoCrash() {
        personalization.failReads = true
        val brokenSettings = object : MemorySettingsRepository {
            override val enabled: Flow<Boolean> = flow { throw IllegalStateException("boom") }
            override suspend fun setEnabled(enabled: Boolean): DataResult<Unit> = DataResult.Ok(Unit)
        }
        val broken = PromptComposer(personalization, MemoryManager(memoryRepo, brokenSettings))

        assertNull(runBlocking { broken.build(1, "Hi there") })
    }
}
