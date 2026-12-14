package com.zelnix.ai.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.personalization.AnswerMode
import com.zelnix.ai.domain.model.personalization.FormatStyle
import com.zelnix.ai.domain.model.personalization.Personality
import com.zelnix.ai.domain.model.personalization.PersonalizationSettings
import com.zelnix.ai.domain.model.personalization.ReplyLanguage
import com.zelnix.ai.domain.profile.ProfileManager
import com.zelnix.ai.testing.FakeActiveProfileStore
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStorePersonalizationRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var profiles: ProfileManager
    private lateinit var repo: DataStorePersonalizationRepository

    @Before
    fun setUp() {
        dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(tmp.root, "personalization.preferences_pb") }
        )
        profiles = ProfileManager(
            FakeActiveProfileStore(),
            DataStoreProfileKeyCleaner(listOf(dataStore)),
            CoroutineScope(Dispatchers.Unconfined)
        )
        repo = DataStorePersonalizationRepository(dataStore, profiles)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    private suspend fun current() = repo.settings.first()

    @Test
    fun defaultsWhenNothingIsStored() = runBlocking<Unit> {
        assertEquals(PersonalizationSettings(), current())
    }

    @Test
    fun everyChoiceIsSavedAndReadBack() = runBlocking<Unit> {
        assertTrue(repo.setPersonality(Personality.JARVIS) is DataResult.Ok)
        assertTrue(repo.setAnswerMode(AnswerMode.STUDY) is DataResult.Ok)
        assertTrue(repo.setFormatStyle(FormatStyle.PLAIN_TEXT) is DataResult.Ok)
        assertTrue(repo.setUserName("  Asha  ") is DataResult.Ok)
        assertTrue(repo.setCustomCharacter("a calm lighthouse keeper") is DataResult.Ok)
        assertTrue(repo.setCustomInstructions("Use\nmetric units.") is DataResult.Ok)
        assertTrue(repo.setPreferredLanguage(ReplyLanguage.HINGLISH) is DataResult.Ok)
        assertTrue(repo.setLanguageLocked(true) is DataResult.Ok)

        assertEquals(
            PersonalizationSettings(
                personality = Personality.JARVIS,
                customCharacter = "a calm lighthouse keeper",
                answerMode = AnswerMode.STUDY,
                formatStyle = FormatStyle.PLAIN_TEXT,
                userName = "Asha",
                customInstructions = "Use metric units.",
                preferredLanguage = ReplyLanguage.HINGLISH,
                languageLocked = true
            ),
            current()
        )
    }

    @Test
    fun invalidTextIsRejectedAndTheOldValueStays() = runBlocking<Unit> {
        repo.setUserName("Asha")

        assertTrue(repo.setUserName("x".repeat(41)) is DataResult.Failed)
        assertTrue(repo.setUserName("my password is hunter2") is DataResult.Failed)

        assertEquals("Asha", current().userName)
    }

    @Test
    fun blankTextClearsTheField() = runBlocking<Unit> {
        repo.setUserName("Asha")
        repo.setCustomInstructions("Be brief.")

        assertTrue(repo.setUserName("   ") is DataResult.Ok)
        assertTrue(repo.setCustomInstructions("") is DataResult.Ok)

        assertEquals("", current().userName)
        assertEquals("", current().customInstructions)
    }

    @Test
    fun theLockNeedsALanguage() = runBlocking<Unit> {
        val refused = repo.setLanguageLocked(true)
        assertTrue(refused is DataResult.Failed)
        assertFalse(current().languageLocked)

        repo.setPreferredLanguage(ReplyLanguage.HINDI)
        assertTrue(repo.setLanguageLocked(true) is DataResult.Ok)
        assertTrue(current().languageLocked)

        assertTrue(repo.setLanguageLocked(false) is DataResult.Ok)
        assertFalse(current().languageLocked)
    }

    @Test
    fun clearingTheLanguageAlsoClearsTheLockForGood() = runBlocking<Unit> {
        repo.setPreferredLanguage(ReplyLanguage.HINDI)
        repo.setLanguageLocked(true)

        repo.setPreferredLanguage(null)
        assertEquals(null, current().preferredLanguage)
        assertFalse(current().languageLocked)

        repo.setPreferredLanguage(ReplyLanguage.ENGLISH)
        assertFalse(current().languageLocked)
    }

    @Test
    fun resetPutsEverythingBackToDefault() = runBlocking<Unit> {
        repo.setPersonality(Personality.FUNNY)
        repo.setUserName("Asha")
        repo.setPreferredLanguage(ReplyLanguage.HINDI)
        repo.setLanguageLocked(true)

        assertTrue(repo.resetAll() is DataResult.Ok)

        assertEquals(PersonalizationSettings(), current())
    }

    @Test
    fun guestSettingsAreSeparateAndVanishAfterTheSession() = runBlocking<Unit> {
        repo.setUserName("Asha")
        repo.setPersonality(Personality.FUNNY)

        assertTrue(profiles.enterGuest() is DataResult.Ok)
        assertEquals(PersonalizationSettings(), current())
        repo.setUserName("Visitor")
        repo.setAnswerMode(AnswerMode.SHORT)
        assertEquals("Visitor", current().userName)

        assertTrue(profiles.exitGuest() is DataResult.Ok)
        val owner = current()
        assertEquals("Asha", owner.userName)
        assertEquals(Personality.FUNNY, owner.personality)
        assertEquals(AnswerMode.BALANCED, owner.answerMode)

        assertTrue(profiles.enterGuest() is DataResult.Ok)
        assertEquals(PersonalizationSettings(), current())
    }

    @Test
    fun resetOnlyAffectsTheActiveProfile() = runBlocking<Unit> {
        repo.setUserName("Asha")
        profiles.enterGuest()
        repo.setUserName("Visitor")

        repo.resetAll()
        assertEquals("", current().userName)

        profiles.exitGuest()
        assertEquals("Asha", current().userName)
    }

    @Test
    fun damagedStoredValuesFallBackToSafeOnes() = runBlocking<Unit> {
        dataStore.edit {
            it[stringPreferencesKey("personality_OWNER")] = "NOT_A_PERSONALITY"
            it[stringPreferencesKey("answer_mode_OWNER")] = "???"
            it[stringPreferencesKey("format_style_OWNER")] = ""
            it[stringPreferencesKey("user_name_OWNER")] = "x".repeat(100)
            it[stringPreferencesKey("instructions_OWNER")] = "line one\nline two"
            it[booleanPreferencesKey("language_locked_OWNER")] = true
        }

        val s = current()

        assertEquals(Personality.DEFAULT, s.personality)
        assertEquals(AnswerMode.BALANCED, s.answerMode)
        assertEquals(FormatStyle.DEFAULT, s.formatStyle)
        assertEquals("x".repeat(40), s.userName)
        assertEquals("line one line two", s.customInstructions)
        assertFalse(s.languageLocked)
    }
}
