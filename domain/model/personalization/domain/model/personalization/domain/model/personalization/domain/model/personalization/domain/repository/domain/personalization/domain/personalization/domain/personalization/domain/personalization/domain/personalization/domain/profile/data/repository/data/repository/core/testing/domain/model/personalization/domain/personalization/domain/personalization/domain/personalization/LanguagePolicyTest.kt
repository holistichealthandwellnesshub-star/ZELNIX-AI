package com.zelnix.ai.domain.personalization

import com.zelnix.ai.domain.model.personalization.ReplyLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguagePolicyTest {

    private fun instruction(
        preferred: ReplyLanguage? = null,
        locked: Boolean = false,
        detected: DetectedLanguage = DetectedLanguage.UNKNOWN
    ) = LanguagePolicy.instruction(preferred, locked, detected)

    @Test
    fun theLockAlwaysWinsWhateverTheUserWrites() {
        for (detected in DetectedLanguage.entries) {
            val text = instruction(ReplyLanguage.HINDI, locked = true, detected = detected)!!
            assertTrue(text.contains("always reply in Hindi"))
            assertTrue(text.contains("Devanagari"))
        }
    }

    @Test
    fun theLockTextAllowsExplicitTranslationsOnly() {
        val text = instruction(ReplyLanguage.ENGLISH, locked = true, detected = DetectedLanguage.HINDI)!!
        assertTrue(text.contains("explicitly asks you to translate"))
    }

    @Test
    fun aLockWithoutALanguageIsIgnored() {
        assertNull(instruction(preferred = null, locked = true, detected = DetectedLanguage.ENGLISH))
        val hindi = instruction(preferred = null, locked = true, detected = DetectedLanguage.HINDI)!!
        assertFalse(hindi.contains("Language lock"))
    }

    @Test
    fun clearHindiAndHinglishGetAMatchingInstructionThatYieldsToTheUser() {
        val hindi = instruction(detected = DetectedLanguage.HINDI)!!
        assertTrue(hindi.contains("Devanagari"))
        assertTrue(hindi.contains("If the user asks for another language"))

        val hinglish = instruction(detected = DetectedLanguage.HINGLISH)!!
        assertTrue(hinglish.contains("Roman alphabet"))
    }

    @Test
    fun theDetectedLanguageBeatsAnUnlockedPreference() {
        val text = instruction(ReplyLanguage.ENGLISH, locked = false, detected = DetectedLanguage.HINDI)!!
        assertTrue(text.contains("Devanagari"))
    }

    @Test
    fun clearEnglishNeedsNoInstructionEvenWithAPreference() {
        assertNull(instruction(detected = DetectedLanguage.ENGLISH))
        assertNull(instruction(ReplyLanguage.HINDI, locked = false, detected = DetectedLanguage.ENGLISH))
    }

    @Test
    fun anUnclearMessageFallsBackToThePreferredLanguage() {
        val text = instruction(ReplyLanguage.HINGLISH, detected = DetectedLanguage.UNKNOWN)!!
        assertTrue(text.contains("Roman alphabet"))
        assertTrue(text.contains("If the user asks for another language"))
        assertFalse(text.contains("Language lock"))
    }

    @Test
    fun nothingChosenAndNothingDetectedMeansNoInstruction() {
        assertNull(instruction())
        assertNotNull(instruction(ReplyLanguage.ENGLISH))
    }
}
