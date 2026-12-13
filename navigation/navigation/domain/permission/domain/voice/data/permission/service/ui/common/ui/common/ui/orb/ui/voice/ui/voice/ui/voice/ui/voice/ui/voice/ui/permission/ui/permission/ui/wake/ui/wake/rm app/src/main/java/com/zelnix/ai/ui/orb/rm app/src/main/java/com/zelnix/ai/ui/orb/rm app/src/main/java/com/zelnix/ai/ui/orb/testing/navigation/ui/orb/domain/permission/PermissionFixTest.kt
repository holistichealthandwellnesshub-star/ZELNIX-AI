package com.zelnix.ai.domain.permission

import org.junit.Assert.assertEquals
import org.junit.Test

class PermissionFixTest {

    @Test
    fun microphoneIsAlwaysAskedWithTheDialog() {
        assertEquals(PermissionFix.REQUEST_DIALOG, AppPermission.MICROPHONE.fixAt(26))
        assertEquals(PermissionFix.REQUEST_DIALOG, AppPermission.MICROPHONE.fixAt(35))
    }

    @Test
    fun notificationsNeedTheDialogOnlyFromAndroid13() {
        assertEquals(PermissionFix.OPEN_NOTIFICATION_SETTINGS, AppPermission.NOTIFICATIONS.fixAt(32))
        assertEquals(PermissionFix.REQUEST_DIALOG, AppPermission.NOTIFICATIONS.fixAt(33))
    }
}
