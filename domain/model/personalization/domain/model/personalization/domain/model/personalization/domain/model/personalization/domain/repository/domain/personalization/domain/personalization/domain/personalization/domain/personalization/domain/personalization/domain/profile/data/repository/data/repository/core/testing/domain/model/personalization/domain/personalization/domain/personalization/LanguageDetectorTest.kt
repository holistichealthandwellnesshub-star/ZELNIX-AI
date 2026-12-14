package com.zelnix.ai.domain.personalization

import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageDetectorTest {

    private fun detect(text: String) = LanguageDetector.detect(text)

    @Test
    fun clearEnglish() {
        assertEquals(DetectedLanguage.ENGLISH, detect("Hello, how are you today?"))
        assertEquals(DetectedLanguage.ENGLISH, detect("What is Kotlin"))
        assertEquals(DetectedLanguage.ENGLISH, detect("I do not know"))
        assertEquals(DetectedLanguage.ENGLISH, detect("WHAT IS THIS??"))
    }

    @Test
    fun hindiInDevanagari() {
        assertEquals(DetectedLanguage.HINDI, detect("आज मौसम कैसा है"))
    }

    @Test
    fun hindiWithAnEnglishWordIsStillHindi() {
        assertEquals(DetectedLanguage.HINDI, detect("मुझे यह email भेजना है"))
    }

    @Test
    fun hinglishInRomanLetters() {
        assertEquals(DetectedLanguage.HINGLISH, detect("kya haal hai"))
        assertEquals(DetectedLanguage.HINGLISH, detect("mujhe kal ka mausam batao"))
        assertEquals(DetectedLanguage.HINGLISH, detect("mujhe ek email likhna hai please"))
    }

    @Test
    fun anEnglishSentenceWithOneHindiWordIsNotHinglish() {
        assertEquals(DetectedLanguage.ENGLISH, detect("What does the word hai mean in this sentence"))
    }

    @Test
    fun aDevanagariWordInsideAnEnglishRequestIsEnglish() {
        assertEquals(DetectedLanguage.ENGLISH, detect("Translate नमस्ते to English"))
    }

    @Test
    fun tooShortOrEmptyIsUnknown() {
        assertEquals(DetectedLanguage.UNKNOWN, detect(""))
        assertEquals(DetectedLanguage.UNKNOWN, detect("   "))
        assertEquals(DetectedLanguage.UNKNOWN, detect("Hello"))
        assertEquals(DetectedLanguage.UNKNOWN, detect("ok"))
        assertEquals(DetectedLanguage.UNKNOWN, detect("12345"))
        assertEquals(DetectedLanguage.UNKNOWN, detect("!!! ???"))
    }

    @Test
    fun otherScriptsAreUnknown() {
        assertEquals(DetectedLanguage.UNKNOWN, detect("こんにちは世界"))
        assertEquals(DetectedLanguage.UNKNOWN, detect("مرحبا بالعالم"))
    }

    @Test
    fun otherLatinLanguagesAreNotMistakenForEnglishOrHinglish() {
        assertEquals(DetectedLanguage.UNKNOWN, detect("hola como estas"))
        assertEquals(DetectedLanguage.UNKNOWN, detect("wie geht es dir"))
    }

    @Test
    fun termsWithoutAnyCommonWordsAreUnknown() {
        assertEquals(DetectedLanguage.UNKNOWN, detect("Kotlin coroutines tutorial"))
    }
}
