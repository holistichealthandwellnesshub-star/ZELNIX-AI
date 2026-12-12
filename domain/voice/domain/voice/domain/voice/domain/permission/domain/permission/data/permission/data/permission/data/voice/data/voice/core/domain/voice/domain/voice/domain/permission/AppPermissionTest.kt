package com.zelnix.ai.domain.permission

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppPermissionTest {

    @Test
    fun manifestNamesAreUniqueAndSensible() {
        assertEquals(AppPermission.entries.size, AppPermission.entries.map { it.manifestName }.toSet().size)
        assertEquals("android.permission.RECORD_AUDIO", AppPermission.MICROPHONE.manifestName)
        assertEquals("android.permission.POST_NOTIFICATIONS", AppPermission.NOTIFICATIONS.manifestName)
    }

    @Test
    fun notificationsAreARuntimePermissionOnlyFromAndroid13() {
        assertFalse(AppPermission.NOTIFICATIONS.isRuntimePermissionAt(32))
        assertTrue(AppPermission.NOTIFICATIONS.isRuntimePermissionAt(33))
        assertTrue(AppPermission.MICROPHONE.isRuntimePermissionAt(26))
    }

    @Test
    fun everyPermissionExplainsWhyItIsNeeded() {
        assertTrue(AppPermission.entries.all { it.title.isNotBlank() && it.reason.length > 20 })
    }
}
