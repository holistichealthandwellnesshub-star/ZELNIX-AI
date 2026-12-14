package com.zelnix.ai.ui.personalization

import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.domain.model.personalization.AnswerMode
import com.zelnix.ai.domain.model.personalization.FormatStyle
import com.zelnix.ai.domain.model.personalization.Personality
import com.zelnix.ai.domain.model.personalization.PersonalizationSettings
import com.zelnix.ai.domain.model.personalization.ReplyLanguage
import com.zelnix.ai.testing.FakePersonalizationRepository
import com.zelnix.ai.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PersonalizationViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repo = FakePersonalizationRepository()

    private fun vm() = PersonalizationViewModel(repo)

    @Test
    fun loadsTheStoredSettings() {
        val stored = PersonalizationSettings(userName = "Asha", personality = Personality.FUNNY)
        val vm = PersonalizationViewModel(FakePersonalizationRepository(stored))
        assertEquals(stored, vm.uiState.value.settings)
        assertTrue(vm.uiState.value.loaded)
    }

    @Test
    fun anUnreadableStoreIsReportedNotHidden() {
        repo.failReads = true
        val state = vm().uiState.value
        assertTrue(state.loaded)
        assertEquals(MessageKind.ERROR, state.message?.kind)
    }

    @Test
    fun choicesAreSavedImmediately() {
        val vm = vm()
        vm.setPersonality(Personality.JARVIS)
        vm.setAnswerMode(AnswerMode.STUDY)
        vm.setFormatStyle(FormatStyle.PLAIN_TEXT)

        val settings = vm.uiState.value.settings
        assertEquals(Personality.JARVIS, settings.personality)
        assertEquals(AnswerMode.STUDY, settings.answerMode)
        assertEquals(FormatStyle.PLAIN_TEXT, settings.formatStyle)
    }

    @Test
    fun aTextFieldShowsTheSavedValueUntilEditedAndTracksUnsavedEdits() {
        val vm = PersonalizationViewModel(FakePersonalizationRepository(PersonalizationSettings(userName = "Asha")))
        assertEquals("Asha", vm.uiState.value.nameText)
        assertFalse(vm.uiState.value.nameDirty)

        vm.setNameInput("Asha Rao")
        assertEquals("Asha Rao", vm.uiState.value.nameText)
        assertTrue(vm.uiState.value.nameDirty)

        vm.setNameInput(" Asha ")
        assertFalse(vm.uiState.value.nameDirty)
    }

    @Test
    fun savingTheNameStoresItAndClearsTheDraft() {
        val vm = vm()
        vm.setNameInput("  Asha  ")
        vm.saveName()

        val state = vm.uiState.value
        assertEquals("Asha", state.settings.userName)
        assertNull(state.nameInput)
        assertFalse(state.nameDirty)
        assertEquals(MessageKind.SUCCESS, state.message?.kind)
    }

    @Test
    fun anInvalidTextKeepsTheDraftAndShowsTheReason() {
        val vm = vm()
        vm.setInstructionsInput("my password is hunter2")
        vm.saveInstructions()

        val state = vm.uiState.value
        assertEquals("", state.settings.customInstructions)
        assertEquals("my password is hunter2", state.instructionsInput)
        assertEquals(MessageKind.ERROR, state.message?.kind)
        assertTrue(state.message!!.text.contains("does not save it"))
        assertTrue(state.instructionsDirty)
    }

    @Test
    fun characterAndInstructionsAreSavedSeparately() {
        val vm = vm()
        vm.setCharacterInput("a patient maths tutor")
        vm.setInstructionsInput("Use metric units.")
        vm.saveCharacter()
        assertEquals("a patient maths tutor", vm.uiState.value.settings.customCharacter)
        assertEquals("Use metric units.", vm.uiState.value.instructionsInput)

        vm.saveInstructions()
        assertEquals("Use metric units.", vm.uiState.value.settings.customInstructions)
    }

    @Test
    fun savingWithoutAnEditDoesNothing() {
        val vm = vm()
        vm.saveName()
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun theLanguageLockIsRefusedUntilALanguageIsChosen() {
        val vm = vm()
        vm.setLanguageLocked(true)
        assertFalse(vm.uiState.value.settings.languageLocked)
        assertEquals(MessageKind.ERROR, vm.uiState.value.message?.kind)

        vm.setPreferredLanguage(ReplyLanguage.HINDI)
        vm.setLanguageLocked(true)
        assertTrue(vm.uiState.value.settings.languageLocked)
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun clearingTheLanguageAlsoTurnsTheLockOff() {
        val vm = vm()
        vm.setPreferredLanguage(ReplyLanguage.HINGLISH)
        vm.setLanguageLocked(true)

        vm.setPreferredLanguage(null)

        assertNull(vm.uiState.value.settings.preferredLanguage)
        assertFalse(vm.uiState.value.settings.languageLocked)
    }

    @Test
    fun resetPutsEverythingBackAndDropsDrafts() {
        val vm = vm()
        vm.setPersonality(Personality.SERIOUS)
        vm.setNameInput("Asha")
        vm.saveName()
        vm.setCharacterInput("draft")

        vm.resetAll()

        val state = vm.uiState.value
        assertTrue(state.settings.isDefault)
        assertNull(state.characterInput)
        assertNull(state.nameInput)
        assertEquals(MessageKind.SUCCESS, state.message?.kind)
    }

    @Test
    fun messagesCanBeDismissed() {
        val vm = vm()
        vm.setLanguageLocked(true)
        vm.dismissMessage()
        assertNull(vm.uiState.value.message)
    }
}
