package com.zelnix.ai.domain.personalization

enum class DetectedLanguage { ENGLISH, HINDI, HINGLISH, UNKNOWN }

/**
 * A rough guess at the language of one message, from its script and common words. It is a
 * heuristic, not AI: it knows only Devanagari Hindi, Roman-letter Hindi (Hinglish) and English,
 * needs at least two Latin words, and says UNKNOWN whenever it is not sure.
 */
object LanguageDetector {

    private val words = Regex("[A-Za-z]+")

    // Romanised Hindi words that are not ordinary English or common Spanish or French words.
    private val hinglishWords = setOf(
        "hai", "hain", "hoon", "kya", "kaise", "kaisa", "kaisi", "kaun", "kab", "kahan", "kyun",
        "kyon", "nahi", "nahin", "nhi", "mujhe", "mera", "meri", "mere", "tum", "tumhe", "tumhara",
        "aap", "aapka", "aapko", "hum", "humein", "hamara", "ko", "ka", "ki", "ke", "mein", "aur",
        "lekin", "magar", "bhi", "toh", "hoga", "hogi", "karo", "karna", "kar", "karke", "batao",
        "bata", "bolo", "chahiye", "chahta", "chahti", "accha", "acha", "theek", "thik", "bahut",
        "bohot", "kuch", "koi", "abhi", "sab", "yeh", "ye", "woh", "wo", "isse", "uska", "iska",
        "liye", "wala", "wali", "samajh"
    )

    // Common English words. Words shared with other languages (such as "a", "no", "me", "was")
    // are left out, so Spanish or German text is not mistaken for English.
    private val englishWords = setOf(
        "the", "is", "are", "were", "and", "you", "your", "what", "how", "why", "when", "where",
        "who", "of", "in", "it", "for", "on", "with", "this", "that", "can", "could", "would",
        "should", "my", "please", "i", "do", "does", "did", "have", "has", "to", "be", "not", "we",
        "they"
    )

    fun detect(text: String): DetectedLanguage {
        var devanagari = 0
        var latin = 0
        var other = 0
        for (c in text) {
            if (!c.isLetter()) continue
            when (Character.UnicodeScript.of(c.code)) {
                Character.UnicodeScript.DEVANAGARI -> devanagari++
                Character.UnicodeScript.LATIN -> latin++
                else -> other++
            }
        }
        val total = devanagari + latin + other
        if (total == 0 || other * 2 > total) return DetectedLanguage.UNKNOWN
        if (devanagari * 2 >= total) return DetectedLanguage.HINDI
        return detectRoman(text)
    }

    private fun detectRoman(text: String): DetectedLanguage {
        val tokens = words.findAll(text).map { it.value.lowercase() }.toList()
        if (tokens.size < 2) return DetectedLanguage.UNKNOWN
        val hindiHits = tokens.count { it in hinglishWords }
        val englishHits = tokens.count { it in englishWords }
        val hinglish = hindiHits >= 2 && hindiHits * 5 >= tokens.size
        val english = englishHits >= 1 && englishHits * 4 >= tokens.size
        return when {
            hinglish && english ->
                if (hindiHits > englishHits) DetectedLanguage.HINGLISH else DetectedLanguage.ENGLISH
            hinglish -> DetectedLanguage.HINGLISH
            english -> DetectedLanguage.ENGLISH
            else -> DetectedLanguage.UNKNOWN
        }
    }
}
