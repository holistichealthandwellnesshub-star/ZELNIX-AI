package com.zelnix.ai.domain.profile

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.testing.FakeActiveProfileStore
import com.zelnix.ai.testing.FakeProfileDataCleaner
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileManagerTest {

    private val events = mutableListOf<String>()
    private val store = FakeActiveProfileStore(events = events)
    private val cleaner = FakeProfileDataCleaner(events)

    private fun manager() = ProfileManager(store, cleaner, CoroutineScope(Dispatchers.Unconfined))

    @Test
    fun startsAsOwnerAndRemovesLeftoverGuestData() {
        val manager = manager()
        assertEquals(ProfileId.OWNER, manager.current.value)
        assertEquals(listOf(ProfileId.GUEST), cleaner.purged)
    }

    @Test
    fun startsAsGuestWhenThatWasSavedAndDoesNotPurge() {
        store.saved = ProfileId.GUEST
        val manager = manager()
        assertEquals(ProfileId.GUEST, manager.current.value)
        assertTrue(cleaner.purged.isEmpty())
    }

    @Test
    fun anUnreadableSavedProfileFailsClosedToGuest() {
        store.readError = IllegalStateException("boom")
        assertEquals(ProfileId.GUEST, manager().current.value)
    }

    @Test
    fun theProfileIsUnknownUntilTheSavedValueHasBeenRead() {
        val gate = CompletableDeferred<Unit>()
        store.gate = gate
        val manager = manager()
        assertNull(manager.current.value)

        gate.complete(Unit)

        assertEquals(ProfileId.OWNER, manager.current.value)
    }

    @Test
    fun enteringGuestCleansFirstThenSavesThenSwitches() = runBlocking<Unit> {
        val manager = manager()
        events.clear()

        assertTrue(manager.enterGuest() is DataResult.Ok)

        assertEquals(ProfileId.GUEST, manager.current.value)
        assertEquals(listOf("purge:GUEST", "write:GUEST"), events)
    }

    @Test
    fun enteringGuestTwiceDoesNothingTheSecondTime() = runBlocking<Unit> {
        val manager = manager()
        manager.enterGuest()
        events.clear()

        assertTrue(manager.enterGuest() is DataResult.Ok)

        assertTrue(events.isEmpty())
    }

    @Test
    fun aFailedCleanupKeepsTheOwnerProfile() = runBlocking<Unit> {
        val manager = manager()
        cleaner.fail = true

        assertTrue(manager.enterGuest() is DataResult.Failed)

        assertEquals(ProfileId.OWNER, manager.current.value)
        assertTrue(store.writes.isEmpty())
    }

    @Test
    fun aFailedSaveKeepsTheOwnerProfile() = runBlocking<Unit> {
        val manager = manager()
        store.failWrites = true

        assertTrue(manager.enterGuest() is DataResult.Failed)

        assertEquals(ProfileId.OWNER, manager.current.value)
    }

    @Test
    fun leavingGuestSwitchesFirstThenDeletesTheGuestSession() = runBlocking<Unit> {
        store.saved = ProfileId.GUEST
        val manager = manager()
        events.clear()

        assertTrue(manager.exitGuest() is DataResult.Ok)

        assertEquals(ProfileId.OWNER, manager.current.value)
        assertEquals(listOf("write:OWNER", "purge:GUEST"), events)
    }

    @Test
    fun leavingGuestStillWorksIfTheCleanupFails() = runBlocking<Unit> {
        store.saved = ProfileId.GUEST
        val manager = manager()
        cleaner.fail = true

        assertTrue(manager.exitGuest() is DataResult.Ok)

        assertEquals(ProfileId.OWNER, manager.current.value)
    }

    @Test
    fun aFailedSaveKeepsTheGuestProfile() = runBlocking<Unit> {
        store.saved = ProfileId.GUEST
        val manager = manager()
        store.failWrites = true

        assertTrue(manager.exitGuest() is DataResult.Failed)

        assertEquals(ProfileId.GUEST, manager.current.value)
    }

    @Test
    fun leavingGuestAsOwnerDoesNothing() = runBlocking<Unit> {
        val manager = manager()
        events.clear()

        assertTrue(manager.exitGuest() is DataResult.Ok)

        assertTrue(events.isEmpty())
        assertEquals(ProfileId.OWNER, manager.current.value)
    }

    @Test
    fun onlyGuestDataIsEverDeleted() = runBlocking<Unit> {
        val manager = manager()
        manager.enterGuest()
        manager.exitGuest()
        manager.enterGuest()

        assertTrue(cleaner.purged.isNotEmpty())
        assertTrue(cleaner.purged.all { it == ProfileId.GUEST })
    }
}
