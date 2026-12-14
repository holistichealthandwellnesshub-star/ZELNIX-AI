package com.zelnix.ai.ui.profile

import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.domain.profile.ProfileManager
import com.zelnix.ai.testing.FakeActiveProfileStore
import com.zelnix.ai.testing.FakeDeviceLock
import com.zelnix.ai.testing.FakeProfileDataCleaner
import com.zelnix.ai.testing.MainDispatcherRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ProfileViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val store = FakeActiveProfileStore()
    private val cleaner = FakeProfileDataCleaner()
    private val lock = FakeDeviceLock(secure = true)

    private fun vm(saved: ProfileId = ProfileId.OWNER): ProfileViewModel {
        store.saved = saved
        val manager = ProfileManager(store, cleaner, CoroutineScope(Dispatchers.Unconfined))
        return ProfileViewModel(manager, lock)
    }

    @Test
    fun startsWithTheSavedProfileAndTheLockState() {
        lock.secure = false
        val state = vm(ProfileId.GUEST).uiState.value
        assertEquals(ProfileId.GUEST, state.profile)
        assertFalse(state.deviceSecure)
        assertFalse(state.working)
        assertNull(state.message)
    }

    @Test
    fun startingGuestModeSwitchesTheProfile() {
        val vm = vm()
        vm.enterGuest()
        assertEquals(ProfileId.GUEST, vm.uiState.value.profile)
        assertNull(vm.uiState.value.message)
        assertFalse(vm.uiState.value.working)
    }

    @Test
    fun aFailedSwitchStaysOwnerAndShowsWhy() {
        val vm = vm()
        store.failWrites = true
        vm.enterGuest()
        val state = vm.uiState.value
        assertEquals(ProfileId.OWNER, state.profile)
        assertEquals(MessageKind.ERROR, state.message?.kind)
    }

    @Test
    fun leavingGuestModeIsRefusedWithoutTheScreenLockWhenOneIsSet() {
        val vm = vm(ProfileId.GUEST)
        vm.exitGuest(credentialConfirmed = false)
        val state = vm.uiState.value
        assertEquals(ProfileId.GUEST, state.profile)
        assertEquals(MessageKind.WARNING, state.message?.kind)
        assertTrue(store.writes.isEmpty())
    }

    @Test
    fun leavingGuestModeWorksAfterTheScreenLockIsConfirmed() {
        val vm = vm(ProfileId.GUEST)
        vm.exitGuest(credentialConfirmed = true)
        assertEquals(ProfileId.OWNER, vm.uiState.value.profile)
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun withoutAScreenLockLeavingGuestModeNeedsNoConfirmation() {
        lock.secure = false
        val vm = vm(ProfileId.GUEST)
        vm.exitGuest(credentialConfirmed = false)
        assertEquals(ProfileId.OWNER, vm.uiState.value.profile)
    }

    @Test
    fun theLockIsReadAgainWhenLeavingSoARemovedLockIsNoticed() {
        val vm = vm(ProfileId.GUEST)
        assertTrue(vm.uiState.value.deviceSecure)
        lock.secure = false
        vm.exitGuest(credentialConfirmed = false)
        assertEquals(ProfileId.OWNER, vm.uiState.value.profile)
        assertFalse(vm.uiState.value.deviceSecure)
    }

    @Test
    fun aNewLockIsNoticedWhenTheScreenIsRefreshed() {
        lock.secure = false
        val vm = vm()
        assertFalse(vm.uiState.value.deviceSecure)
        lock.secure = true
        vm.refreshDeviceLock()
        assertTrue(vm.uiState.value.deviceSecure)
    }

    @Test
    fun cancellingTheScreenLockKeepsGuestModeAndSaysSo() {
        val vm = vm(ProfileId.GUEST)
        vm.credentialNotConfirmed()
        assertEquals(ProfileId.GUEST, vm.uiState.value.profile)
        assertEquals(MessageKind.INFO, vm.uiState.value.message?.kind)

        vm.dismissMessage()
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun anUnavailableScreenLockCheckKeepsGuestModeAndShowsAnError() {
        val vm = vm(ProfileId.GUEST)
        vm.credentialUnavailable()
        assertEquals(ProfileId.GUEST, vm.uiState.value.profile)
        assertEquals(MessageKind.ERROR, vm.uiState.value.message?.kind)
    }
}
