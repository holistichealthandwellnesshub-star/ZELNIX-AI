package com.zelnix.ai.domain.nexora

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IntentEngineTest {

    private val engine = IntentEngine()

    @Test
    fun detectsCoding() {
        assertEquals(NexoraIntent.CODING, engine.classify("Fix this Kotlin bug"))
        assertEquals(NexoraIntent.CODING, engine.classify("KOTLIN"))
        assertEquals(NexoraIntent.CODING, engine.classify("```fun main() {}```"))
    }

    @Test
    fun detectsStudyWritingAndPlanning() {
        assertEquals(NexoraIntent.STUDY, engine.classify("Help me with my physics homework"))
        assertEquals(NexoraIntent.WRITING, engine.classify("Write an email to my boss"))
        assertEquals(NexoraIntent.PLANNING, engine.classify("Plan my week"))
    }

    @Test
    fun unmatchedTextIsGeneral() {
        assertEquals(NexoraIntent.GENERAL, engine.classify("Hello, how are you?"))
        assertEquals(NexoraIntent.GENERAL, engine.classify(""))
    }

    @Test
    fun keywordsMustBeWholeWords() {
        assertEquals(NexoraIntent.GENERAL, engine.classify("I love the terror genre"))
    }

    @Test
    fun tiesGoToTheHigherPriorityIntent() {
        assertEquals(NexoraIntent.CODING, engine.classify("write code"))
    }

    @Test
    fun everyIntentHasAPromptThatNamesTheProductAndItsLimits() {
        NexoraIntent.entries.forEach { intent ->
            val prompt = NexoraPrompts.systemPrompt(intent)
            assertTrue(prompt.contains("ZELNIX AI"))
            assertTrue(prompt.contains("cannot browse the web"))
            assertTrue(prompt.contains(intent.guidance))
        }
    }
}
