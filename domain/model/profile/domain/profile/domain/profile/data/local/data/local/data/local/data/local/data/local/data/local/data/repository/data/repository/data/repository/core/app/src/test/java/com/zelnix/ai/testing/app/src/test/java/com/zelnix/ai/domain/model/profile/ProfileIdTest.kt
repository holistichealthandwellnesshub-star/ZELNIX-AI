package com.zelnix.ai.domain.model.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileIdTest {

    @Test
    fun lookupByName() {
        assertEquals(ProfileId.OWNER, ProfileId.fromName("OWNER"))
        assertEquals(ProfileId.GUEST, ProfileId.fromName("GUEST"))
        assertNull(ProfileId.fromName("owner"))
        assertNull(ProfileId.fromName("ADMIN"))
        assertNull(ProfileId.fromName(null))
    }

    @Test
    fun displayNames() {
        assertEquals("Owner", ProfileId.OWNER.displayName)
        assertEquals("Guest", ProfileId.GUEST.displayName)
    }
}
