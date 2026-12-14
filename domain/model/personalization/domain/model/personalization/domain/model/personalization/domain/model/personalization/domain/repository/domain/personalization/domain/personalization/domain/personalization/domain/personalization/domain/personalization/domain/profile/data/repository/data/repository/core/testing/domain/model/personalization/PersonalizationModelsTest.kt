package com.zelnix.ai.domain.model.personalization

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalizationModelsTest {

    @Test
    fun theSevenSpecPersonalitiesArePresentAfterTheDefault() {
        assertEquals(
            listOf("DEFAULT", "FRIENDLY", "PROFESSIONAL", "FUNNY", "SERIOUS", "MOTIVATIONAL", "JARVIS", "CASUAL"),
            Personality.entries.map { it.name }
        )
    }

    @Test
    fun onlyTheDefaultPersonalityAddsNothingToThePrompt() {
        assertNull(Personality.DEFAULT.guidance)
        assertTrue(Personality.entries.filter { it != Personality.DEFAULT }.all { !it.guidance.isNullOrBlank() })
    }

    @Test
    fun jarvisIsAToneAndNeverAClaimToBeAFictionalCharacter() {
        assertTrue(Personality.JARVIS.guidance!!.contains("Do not claim to be any fictional character"))
    }

    @Test
    fun funnyAndMotivationalHaveSafetyLimits() {
        assertTrue(Personality.FUNNY.guidance!!.contains("sensitive"))
        assertTrue(Personality.MOTIVATIONAL.guidance!!.contains("Do not make promises"))
    }

    @Test
    fun theSevenAnswerModesFollowTheSpec() {
        assertEquals(
            listOf("BALANCED", "DETAILED", "SHORT", "STUDY", "TECHNICAL", "CREATIVE", "MISSION"),
            AnswerMode.entries.map { it.name }
        )
        assertNull(AnswerMode.BALANCED.guidance)
        assertTrue(AnswerMode.entries.filter { it != AnswerMode.BALANCED }.all { !it.guidance.isNullOrBlank() })
    }

    @Test
    fun missionModeIsOnlyAPlanAndSaysSo() {
        assertTrue(AnswerMode.MISSION.guidance!!.contains("cannot carry out any step yourself"))
    }

    @Test
    fun formatStyles() {
        assertNull(FormatStyle.DEFAULT.guidance)
        assertTrue(FormatStyle.PLAIN_TEXT.guidance!!.contains("no markdown"))
        assertTrue(FormatStyle.STRUCTURED.guidance!!.contains("bullet"))
    }

    @Test
    fun replyLanguagesNameTheirScript() {
        assertTrue(ReplyLanguage.HINDI.instruction.contains("Devanagari"))
        assertTrue(ReplyLanguage.HINGLISH.instruction.contains("Roman"))
        assertEquals("Reply in English.", ReplyLanguage.ENGLISH.instruction)
    }

    @Test
    fun labelsAreUniqueWithinEachEnum() {
        assertEquals(Personality.entries.size, Personality.entries.map { it.label }.toSet().size)
        assertEquals(AnswerMode.entries.size, AnswerMode.entries.map { it.label }.toSet().size)
        assertEquals(FormatStyle.entries.size, FormatStyle.entries.map { it.label }.toSet().size)
        assertEquals(ReplyLanguage.entries.size, ReplyLanguage.entries.map { it.label }.toSet().size)
    }

    @Test
    fun lookupsByName() {
        assertEquals(Personality.JARVIS, Personality.fromName("JARVIS"))
        assertNull(Personality.fromName("jarvis"))
        assertEquals(AnswerMode.STUDY, AnswerMode.fromName("STUDY"))
        assertNull(AnswerMode.fromName(null))
        assertEquals(FormatStyle.PLAIN_TEXT, FormatStyle.fromName("PLAIN_TEXT"))
        assertEquals(ReplyLanguage.HINGLISH, ReplyLanguage.fromName("HINGLISH"))
        assertNull(ReplyLanguage.fromName("KLINGON"))
    }

    @Test
    fun noLegacyBranding() {
        val legacy = Regex("\\b(yasmin|sara)\\b", RegexOption.IGNORE_CASE)
        val texts = Personality.entries.flatMap { listOf(it.label, it.summary, it.guidance.orEmpty()) } +
            AnswerMode.entries.flatMap { listOf(it.label, it.summary, it.guidance.orEmpty()) }
        assertTrue(texts.none { legacy.containsMatchIn(it) })
    }

    @Test
    fun defaultSettingsAreDefault() {
        assertTrue(PersonalizationSettings().isDefault)
        assertFalse(PersonalizationSettings(userName = "Asha").isDefault)
    }
}
