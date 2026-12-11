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
    fun otherFeaturesOpenTheirDetailPage() {
        assertEquals("feature/1", Routes.destinationForFeature(1))
        assertEquals("feature/44", Routes.destinationForFeature(44))
    }

    @Test
    fun chatRoutes() {
        assertEquals("chat/-1", Routes.chat(null))
        assertEquals("chat/7", Routes.chat(7))
        assertEquals("chat/{chatId}", Routes.CHAT_PATTERN)
    }
}
