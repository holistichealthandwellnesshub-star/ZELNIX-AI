package com.zelnix.ai.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zelnix.ai.data.repository.RoomChatRepository
import com.zelnix.ai.data.repository.RoomProfileDataCleaner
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
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfileIsolationTest {

    private lateinit var database: ZelnixDatabase
    private lateinit var profiles: ProfileManager
    private lateinit var chats: RoomChatRepository
    private var clock = 0L

    private class InMemoryProfileStore : ActiveProfileStore {
        private var saved = ProfileId.OWNER
        override suspend fun read(): ProfileId = saved
        override suspend fun write(profile: ProfileId): DataResult<Unit> {
            saved = profile
            return DataResult.Ok(Unit)
        }
    }

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ZelnixDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        profiles = ProfileManager(
            store = InMemoryProfileStore(),
            cleaner = RoomProfileDataCleaner(database),
            scope = CoroutineScope(Dispatchers.Unconfined)
        )
        profiles.awaitProfile()
        chats = RoomChatRepository(database.chatDao(), profiles) { ++clock }
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun ownerAndGuestCannotSeeOrDeleteEachOthersChats() = runBlocking {
        val ownerChat = (chats.createChat("Owner chat") as DataResult.Ok).value
        val ownerMessage = (chats.addMessage(ownerChat, com.zelnix.ai.domain.model.chat.ChatRole.USER, "Owner secret") as DataResult.Ok).value

        assertEquals(1, chats.observeChats().first().size)
        assertTrue(profiles.enterGuest() is DataResult.Ok)
        assertTrue(chats.observeChats().first().isEmpty())
        assertTrue(chats.getChat(ownerChat) == null)
        assertTrue(chats.deleteMessage(ownerMessage) is DataResult.Failed)

        val guestChat = (chats.createChat("Guest chat") as DataResult.Ok).value
        assertEquals(1, chats.observeChats().first().size)
        assertEquals("Guest chat", chats.getChat(guestChat)?.title)

        assertTrue(profiles.exitGuest() is DataResult.Ok)
        assertEquals(listOf("Owner chat"), chats.observeChats().first().map { it.title })
        assertEquals("Owner secret", chats.observeMessages(ownerChat).first().single().content)
        assertTrue(chats.getChat(guestChat) == null)
    }
}
