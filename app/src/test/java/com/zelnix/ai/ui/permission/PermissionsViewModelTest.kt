package com.zelnix.ai.ui.permission

import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.testing.FakePermissionChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionsViewModelTest {

    @Test
    fun reportsEveryPermission() {
        val vm = PermissionsViewModel(FakePermissionChecker(setOf(AppPermission.MICROPHONE)))
        assertEquals(AppPermission.entries.toSet(), vm.granted.value.keys)
        assertTrue(vm.granted.value.getValue(AppPermission.MICROPHONE))
        assertFalse(vm.granted.value.getValue(AppPermission.NOTIFICATIONS))
    }

    @Test
    fun refreshPicksUpChanges() {
        val checker = FakePermissionChecker(emptySet())
        val vm = PermissionsViewModel(checker)
        assertFalse(vm.granted.value.getValue(AppPermission.MICROPHONE))

        checker.granted = setOf(AppPermission.MICROPHONE)
        vm.refresh()

        assertTrue(vm.granted.value.getValue(AppPermission.MICROPHONE))
    }
}
