package com.zelnix.ai.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class RoutesTest {

    @Test
    fun providerAndModelFeaturesOpenTheAiSettingsScreen() {
        assertEquals(Routes.AI_SETTINGS, Routes.destinationForFeature(5))
        assertEquals(Routes.AI_SETTINGS, Routes.destinationForFeature(36))
    }

    @Test
    fun chatFeatureOpensTheChatList() {
        assertEquals(Routes.CHAT_LIST, Routes.destinationForFeature(13))
    }

    @Test
    fun voiceFeaturesOpenTheirScreens() {
        assertEquals(Routes.VOICE_SETTINGS, Routes.destinationForFeature(9))
        assertEquals(Routes.VOICE_SETTINGS, Routes.destinationForFeature(10))
        assertEquals("voice/-1", Routes.destinationForFeature(12))
        assertEquals(Routes.WAKE_WORD, Routes.destinationForFeature(11))
        assertEquals(Routes.WAKE_WORD, Routes.destinationForFeature(25))
        assertEquals(Routes.PERMISSIONS, Routes.destinationForFeature(24))
    }

    @Test
    fun memoryPersonalizationLanguageAndProfileFeaturesOpenTheirScreens() {
        assertEquals(Routes.MEMORY, Routes.destinationForFeature(15))
        assertEquals(Routes.PERSONALIZATION, Routes.destinationForFeature(8))
        assertEquals(Routes.PERSONALIZATION, Routes.destinationForFeature(16))
        assertEquals(Routes.PERSONALIZATION, Routes.destinationForFeature(37))
        assertEquals(Routes.LANGUAGE, Routes.destinationForFeature(14))
        assertEquals(Routes.PROFILE, Routes.destinationForFeature(17))
    }

    @Test
    fun otherFeaturesOpenTheirDetailPage() {
        assertEquals("feature/1", Routes.destinationForFeature(1))
        assertEquals("feature/44", Routes.destinationForFeature(44))
    }

    @Test
    fun chatAndVoiceRoutes() {
        assertEquals("chat/-1", Routes.chat(null))
        assertEquals("chat/7", Routes.chat(7))
        assertEquals("chat/{chatId}", Routes.CHAT_PATTERN)
        assertEquals("voice/-1", Routes.voice(null))
        assertEquals("voice/7", Routes.voice(7))
        assertEquals("voice/{voiceChatId}", Routes.VOICE_PATTERN)
    }
}
