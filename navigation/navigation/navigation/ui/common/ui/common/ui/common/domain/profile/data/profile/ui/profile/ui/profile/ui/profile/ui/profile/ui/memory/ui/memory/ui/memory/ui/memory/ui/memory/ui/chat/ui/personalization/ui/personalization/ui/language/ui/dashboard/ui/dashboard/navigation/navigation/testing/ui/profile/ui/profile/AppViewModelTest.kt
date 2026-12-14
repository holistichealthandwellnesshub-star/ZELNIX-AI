package com.zelnix.ai.ui.profile

import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.domain.profile.ProfileManager
import com.zelnix.ai.testing.FakeActiveProfileStore
import com.zelnix.ai.testing.FakeProfileDataCleaner
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppViewModelTest {

    @Test
    fun exposesTheActiveProfile() {
        val manager = ProfileManager(
            FakeActiveProfileStore(saved = ProfileId.GUEST),
            FakeProfileDataCleaner(),
            CoroutineScope(Dispatchers.Unconfined)
        )
        assertEquals(ProfileId.GUEST, AppViewModel(manager).profile.value)
    }

    @Test
    fun theProfileIsNullUntilItHasBeenRead() {
        val gate = CompletableDeferred<Unit>()
        val store = FakeActiveProfileStore().also { it.gate = gate }
        val manager = ProfileManager(store, FakeProfileDataCleaner(), CoroutineScope(Dispatchers.Unconfined))
        val vm = AppViewModel(manager)
        assertNull(vm.profile.value)

        gate.complete(Unit)

        assertEquals(ProfileId.OWNER, vm.profile.value)
    }
}
