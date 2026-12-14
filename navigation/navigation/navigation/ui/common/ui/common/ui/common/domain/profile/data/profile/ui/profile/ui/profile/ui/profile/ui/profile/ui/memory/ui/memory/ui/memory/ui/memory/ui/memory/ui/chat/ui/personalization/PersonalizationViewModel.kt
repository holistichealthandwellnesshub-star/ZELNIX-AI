package com.zelnix.ai.ui.personalization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.core.UiMessage
import com.zelnix.ai.domain.memory.MemoryRules
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.personalization.AnswerMode
import com.zelnix.ai.domain.model.personalization.FormatStyle
import com.zelnix.ai.domain.model.personalization.Personality
import com.zelnix.ai.domain.model.personalization.PersonalizationSettings
import com.zelnix.ai.domain.model.personalization.ReplyLanguage
import com.zelnix.ai.domain.repository.PersonalizationRepository
import com.zelnix.ai.zelnixApplication
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Text fields hold null until the user edits them, so they then show the saved value. */
data class PersonalizationUiState(
    val settings: PersonalizationSettings = PersonalizationSettings(),
    val loaded: Boolean = false,
    val nameInput: String? = null,
    val characterInput: String? = null,
    val instructionsInput: String? = null,
    val message: UiMessage? = null
) {
    val nameText: String get() = nameInput ?: settings.userName
    val characterText: String get() = characterInput ?: settings.customCharacter
    val instructionsText: String get() = instructionsInput ?: settings.customInstructions

    val nameDirty: Boolean
        get() = nameInput?.let { MemoryRules.flatten(it) != settings.userName } ?: false
    val characterDirty: Boolean
        get() = characterInput?.let { MemoryRules.flatten(it) != settings.customCharacter } ?: false
    val instructionsDirty: Boolean
        get() = instructionsInput?.let { MemoryRules.flatten(it) != settings.customInstructions } ?: false
}

class PersonalizationViewModel(private val repository: PersonalizationRepository) : ViewModel() {

    private val _state = MutableStateFlow(PersonalizationUiState())
    val uiState: StateFlow<PersonalizationUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.settings
                .catch {
                    _state.update { s ->
                        s.copy(
                            loaded = true,
                            message = UiMessage("Could not read your settings.", MessageKind.ERROR)
                        )
                    }
                }
                .collect { settings -> _state.update { it.copy(settings = settings, loaded = true) } }
        }
    }

    fun setPersonality(personality: Personality) = change { repository.setPersonality(personality) }

    fun setAnswerMode(mode: AnswerMode) = change { repository.setAnswerMode(mode) }

    fun setFormatStyle(style: FormatStyle) = change { repository.setFormatStyle(style) }

    fun setPreferredLanguage(language: ReplyLanguage?) =
        change { repository.setPreferredLanguage(language) }

    fun setLanguageLocked(locked: Boolean) = change { repository.setLanguageLocked(locked) }

    fun setNameInput(text: String) = _state.update { it.copy(nameInput = text) }

    fun setCharacterInput(text: String) = _state.update { it.copy(characterInput = text) }

    fun setInstructionsInput(text: String) = _state.update { it.copy(instructionsInput = text) }

    fun saveName() {
        val input = _state.value.nameInput ?: return
        change("Name saved.", { it.copy(nameInput = null) }) { repository.setUserName(input) }
    }

    fun saveCharacter() {
        val input = _state.value.characterInput ?: return
        change("Character saved.", { it.copy(characterInput = null) }) {
            repository.setCustomCharacter(input)
        }
    }

    fun saveInstructions() {
        val input = _state.value.instructionsInput ?: return
        change("Instructions saved.", { it.copy(instructionsInput = null) }) {
            repository.setCustomInstructions(input)
        }
    }

    fun resetAll() = change(
        "Everything was reset to the defaults.",
        { it.copy(nameInput = null, characterInput = null, instructionsInput = null) }
    ) { repository.resetAll() }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    private fun change(
        success: String? = null,
        onSuccess: (PersonalizationUiState) -> PersonalizationUiState = { it },
        block: suspend () -> DataResult<Unit>
    ) {
        viewModelScope.launch {
            when (val result = block()) {
                is DataResult.Ok -> _state.update {
                    onSuccess(it).copy(message = success?.let { text -> UiMessage(text, MessageKind.SUCCESS) })
                }
                is DataResult.Failed -> _state.update {
                    it.copy(message = UiMessage(result.message, MessageKind.ERROR))
                }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { PersonalizationViewModel(zelnixApplication().container.personalizationRepository) }
        }
    }
}
