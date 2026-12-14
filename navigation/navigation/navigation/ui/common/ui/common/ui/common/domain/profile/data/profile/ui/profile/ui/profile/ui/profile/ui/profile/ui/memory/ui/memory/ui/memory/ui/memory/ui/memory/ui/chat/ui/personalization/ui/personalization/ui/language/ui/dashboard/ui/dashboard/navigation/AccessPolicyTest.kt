package com.zelnix.ai.navigation

import com.zelnix.ai.domain.model.profile.ProfileId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessPolicyTest {

    @Test
    fun everyRouteIsListedOnceAndClassifiedAsAllowedOrRestricted() {
        assertEquals("duplicate routes", Routes.ALL.size, Routes.ALL.toSet().size)
        assertEquals(Routes.ALL.toSet(), AccessPolicy.guestAllowed + AccessPolicy.guestRestricted)
        assertTrue(AccessPolicy.guestAllowed.intersect(AccessPolicy.guestRestricted).isEmpty())
        assertTrue(Routes.ALL.containsAll(AccessPolicy.guestRestricted))
    }

    @Test
    fun theOwnerCanOpenEverything() {
        Routes.ALL.forEach { assertTrue(it, AccessPolicy.isAllowed(it, ProfileId.OWNER)) }
    }

    @Test
    fun aGuestCannotOpenKeyOrBackgroundMicrophoneScreens() {
        assertFalse(AccessPolicy.isAllowed(Routes.AI_SETTINGS, ProfileId.GUEST))
        assertFalse(AccessPolicy.isAllowed(Routes.VOICE_SETTINGS, ProfileId.GUEST))
        assertFalse(AccessPolicy.isAllowed(Routes.WAKE_WORD, ProfileId.GUEST))
    }

    @Test
    fun aGuestCanUseChatVoiceMemoryAndPersonalizationAndSwitchBack() {
        listOf(
            Routes.DASHBOARD, Routes.SETTINGS, Routes.CHAT_LIST, Routes.CHAT_PATTERN,
            Routes.VOICE_PATTERN, Routes.MEMORY, Routes.PERSONALIZATION, Routes.LANGUAGE,
            Routes.PERMISSIONS, Routes.PROFILE, Routes.FEATURE_PATTERN
        ).forEach { assertTrue(it, AccessPolicy.isAllowed(it, ProfileId.GUEST)) }
    }

    @Test
    fun anUnclassifiedRouteIsBlockedForGuestsButNotForTheOwner() {
        assertFalse(AccessPolicy.isAllowed("brand_new_screen", ProfileId.GUEST))
        assertTrue(AccessPolicy.isAllowed("brand_new_screen", ProfileId.OWNER))
    }

    @Test
    fun restrictedScreensExplainWhy() {
        AccessPolicy.guestRestricted.forEach {
            assertTrue(it, AccessPolicy.restrictedReason(it).contains("only the owner"))
        }
        assertTrue(AccessPolicy.restrictedReason("other").isNotBlank())
    }

    @Test
    fun onlyARealSwitchBetweenProfilesCountsAsAChange() {
        assertTrue(AccessPolicy.profileChanged(ProfileId.OWNER, ProfileId.GUEST))
        assertTrue(AccessPolicy.profileChanged(ProfileId.GUEST, ProfileId.OWNER))
        assertFalse(AccessPolicy.profileChanged(null, ProfileId.OWNER))
        assertFalse(AccessPolicy.profileChanged(ProfileId.OWNER, null))
        assertFalse(AccessPolicy.profileChanged(ProfileId.OWNER, ProfileId.OWNER))
    }
}
