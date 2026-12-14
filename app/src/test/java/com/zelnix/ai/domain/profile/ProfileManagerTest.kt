package com.zelnix.ai.domain.profile

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileManagerTest {

    private class Store(var saved: ProfileId = ProfileId.OWNER) : ActiveProfileStore {
        var failWrite = false
        override suspend fun read(): ProfileId = saved
        override suspend fun write(profile: ProfileId): DataResult<Unit> {
            if (failWrite) return DataResult.Failed("write failed")
            saved = profile
            return DataResult.Ok(Unit)
        }
    }

    private class Cleaner : ProfileDataCleaner {
        val purged = mutableListOf<ProfileId>()
        var fail = false
        override suspend fun purge(profile: ProfileId): DataResult<Unit> {
            purged += profile
            return if (fail) DataResult.Failed("cleanup failed") else DataResult.Ok(Unit)
        }
    }

    private fun manager(store: Store, cleaner: Cleaner) = ProfileManager(
        store = store,
        cleaner = cleaner,
        scope = CoroutineScope(Dispatchers.Unconfined)
    )

    @Test
    fun ownerStartupClearsAnyLeftoverGuestSession() = runBlocking {
        val cleaner = Cleaner()
        val profiles = manager(Store(ProfileId.OWNER), cleaner)

        assertEquals(ProfileId.OWNER, profiles.awaitProfile())
        assertEquals(listOf(ProfileId.GUEST), cleaner.purged)
    }

    @Test
    fun enteringGuestPurgesOldGuestDataBeforeSwitching() = runBlocking {
        val cleaner = Cleaner()
        val store = Store(ProfileId.OWNER)
        val profiles = manager(store, cleaner)

        assertTrue(profiles.enterGuest() is DataResult.Ok)
        assertEquals(ProfileId.GUEST, profiles.awaitProfile())
        assertEquals(ProfileId.GUEST, store.saved)
        assertEquals(listOf(ProfileId.GUEST, ProfileId.GUEST), cleaner.purged)
    }

    @Test
    fun failedGuestCleanupPreventsEnteringGuest() = runBlocking {
        val cleaner = Cleaner().apply { fail = true }
        val store = Store(ProfileId.OWNER)
        val profiles = manager(store, cleaner)

        assertTrue(profiles.enterGuest() is DataResult.Failed)
        assertEquals(ProfileId.OWNER, profiles.awaitProfile())
        assertEquals(ProfileId.OWNER, store.saved)
    }

    @Test
    fun failedCleanupWhenLeavingGuestIsReported() = runBlocking {
        val cleaner = Cleaner()
        val store = Store(ProfileId.GUEST)
        val profiles = manager(store, cleaner)
        profiles.awaitProfile()
        cleaner.fail = true

        assertTrue(profiles.exitGuest() is DataResult.Failed)
        assertEquals(ProfileId.OWNER, profiles.awaitProfile())
        assertEquals(ProfileId.OWNER, store.saved)
    }

    @Test
    fun failedStoreWriteDoesNotChangeTheActiveProfile() = runBlocking {
        val cleaner = Cleaner()
        val store = Store(ProfileId.OWNER).apply { failWrite = true }
        val profiles = manager(store, cleaner)

        assertTrue(profiles.enterGuest() is DataResult.Failed)
        assertEquals(ProfileId.OWNER, profiles.awaitProfile())
    }
}
