package com.zelnix.ai.navigation

import com.zelnix.ai.domain.model.profile.ProfileId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks that every feature tile leads somewhere real, and that guest access matches the policy. */
class RouteCoverageTest {

    // Features whose screens hold the owner's API keys or use the microphone in the background.
    private val blockedForGuests = setOf(5, 36, 9, 10, 11, 25)

    private fun matches(pattern: String, destination: String): Boolean {
        val regex = pattern.split(Regex("\\{[^}]*\\}")).joinToString("[^/]+") { Regex.escape(it) }
        return Regex(regex).matches(destination)
    }

    private fun patternFor(destination: String): String? =
        Routes.ALL.firstOrNull { matches(it, destination) }

    @Test
    fun thePatternMatcherWorks() {
        assertTrue(matches("chat/{chatId}", "chat/-1"))
        assertTrue(matches("chat/{chatId}", "chat/42"))
        assertFalse(matches("chat/{chatId}", "chat/"))
        assertFalse(matches("chat/{chatId}", "chats"))
        assertTrue(matches("dashboard", "dashboard"))
        assertFalse(matches("dashboard", "dashboard2"))
    }

    @Test
    fun everyFeatureLeadsToAClassifiedRoute() {
        for (id in 1..44) {
            val destination = Routes.destinationForFeature(id)
            assertNotNull("Feature $id leads to an unknown route: $destination", patternFor(destination))
        }
    }

    @Test
    fun guestsReachEveryFeatureScreenExceptKeyAndBackgroundMicrophoneOnes() {
        for (id in 1..44) {
            val pattern = patternFor(Routes.destinationForFeature(id))!!
            assertEquals(
                "feature $id ($pattern)",
                id !in blockedForGuests,
                AccessPolicy.isAllowed(pattern, ProfileId.GUEST)
            )
        }
    }

    @Test
    fun theOwnerReachesEveryFeatureScreen() {
        for (id in 1..44) {
            val pattern = patternFor(Routes.destinationForFeature(id))!!
            assertTrue("feature $id", AccessPolicy.isAllowed(pattern, ProfileId.OWNER))
        }
    }
}
