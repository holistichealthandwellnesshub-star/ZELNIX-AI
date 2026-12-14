package com.zelnix.ai.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.zelnix.ai.data.local.ZelnixDatabase
import com.zelnix.ai.domain.automation.AutomationOutcome
import com.zelnix.ai.domain.automation.AutomationRecordRules
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.domain.profile.ActiveProfileStore
import com.zelnix.ai.domain.profile.ProfileManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RoomAutomationHistoryRepositoryTest {

    private lateinit var db: ZelnixDatabase
    private lateinit var profiles: ProfileManager
    private lateinit var repo: RoomAutomationHistoryRepository
    private var clock = 0L

    private class MemoryProfileStore : ActiveProfileStore {
        var saved = ProfileId.OWNER
        override suspend fun read(): ProfileId = saved
        override suspend fun write(profile: ProfileId): DataResult<Unit> {
            saved = profile
            return DataResult.Ok(Unit)
        }
    }

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ZelnixDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        profiles = ProfileManager(
            MemoryProfileStore(),
            RoomProfileDataCleaner(db),
            CoroutineScope(Dispatchers.Unconfined)
        )
        repo = RoomAutomationHistoryRepository(db.automationHistoryDao(), profiles) { ++clock }
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun add(message: String) =
        repo.add("open_app", "Open app", AutomationOutcome.SUCCEEDED, message)

    @Test
    fun entriesAreStoredNewestFirstAndMessagesAreClipped() = runBlocking<Unit> {
        assertTrue(add("first") is DataResult.Ok)
        assertTrue(add("x".repeat(500)) is DataResult.Ok)

        val records = repo.observe().first()
        assertEquals(2, records.size)
        assertEquals(AutomationRecordRules.MAX_MESSAGE, records[0].message.length)
        assertEquals("first", records[1].message)
    }

    @Test
    fun onlyTheNewestTwoHundredAreKept() = runBlocking<Unit> {
        repeat(AutomationRecordRules.MAX_KEPT + 5) { add("m$it") }
        val records = repo.observe().first()
        assertEquals(AutomationRecordRules.MAX_KEPT, records.size)
        assertEquals("m${AutomationRecordRules.MAX_KEPT + 4}", records.first().message)
    }

    @Test
    fun clearOnlyAffectsTheActiveProfile() = runBlocking<Unit> {
        add("owner entry")
        profiles.enterGuest()
        add("guest entry")

        assertTrue(repo.clear() is DataResult.Ok)

        assertTrue(repo.observe().first().isEmpty())
        assertEquals(1, db.automationHistoryDao().count("OWNER"))
    }

    @Test
    fun guestHistoryIsSeparateAndRemovedWhenTheSessionEnds() = runBlocking<Unit> {
        add("owner entry")

        profiles.enterGuest()
        assertTrue(repo.observe().first().isEmpty())
        add("guest entry")
        assertEquals(listOf("guest entry"), repo.observe().first().map { it.message })

        profiles.exitGuest()
        assertEquals(listOf("owner entry"), repo.observe().first().map { it.message })
        assertEquals(0, db.automationHistoryDao().count("GUEST"))
    }
}
