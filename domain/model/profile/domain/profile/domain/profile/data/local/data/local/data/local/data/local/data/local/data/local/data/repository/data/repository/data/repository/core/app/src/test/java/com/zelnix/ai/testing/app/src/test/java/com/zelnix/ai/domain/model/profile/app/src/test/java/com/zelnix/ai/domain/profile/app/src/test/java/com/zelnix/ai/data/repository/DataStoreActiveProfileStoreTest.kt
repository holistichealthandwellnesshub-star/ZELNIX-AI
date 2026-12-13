package com.zelnix.ai.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreActiveProfileStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private fun file() = File(tmp.root, "profile.preferences_pb")

    private fun dataStore(): DataStore<Preferences> =
        DataStoreActiveProfileStore.createDataStore(scope) { file() }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun aFreshInstallIsTheOwner() = runBlocking<Unit> {
        assertEquals(ProfileId.OWNER, DataStoreActiveProfileStore(dataStore()).read())
    }

    @Test
    fun theSavedProfileIsReadBack() = runBlocking<Unit> {
        val store = DataStoreActiveProfileStore(dataStore())
        assertTrue(store.write(ProfileId.GUEST) is DataResult.Ok)
        assertEquals(ProfileId.GUEST, store.read())
        assertTrue(store.write(ProfileId.OWNER) is DataResult.Ok)
        assertEquals(ProfileId.OWNER, store.read())
    }

    @Test
    fun anUnrecognisedValueFailsClosedToGuest() = runBlocking<Unit> {
        val dataStore = dataStore()
        dataStore.edit { it[DataStoreActiveProfileStore.KEY] = "ADMIN" }
        assertEquals(ProfileId.GUEST, DataStoreActiveProfileStore(dataStore).read())
    }

    @Test
    fun aCorruptFileFailsClosedToGuestAndTheOwnerCanSwitchBack() = runBlocking<Unit> {
        file().writeBytes(ByteArray(64) { 0xFF.toByte() })
        val store = DataStoreActiveProfileStore(dataStore())

        assertEquals(ProfileId.GUEST, store.read())

        assertTrue(store.write(ProfileId.OWNER) is DataResult.Ok)
        assertEquals(ProfileId.OWNER, store.read())
    }
}
