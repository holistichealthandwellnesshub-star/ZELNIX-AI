package com.zelnix.ai.ui.wake

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.core.UiMessage
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.domain.permission.PermissionChecker
import com.zelnix.ai.domain.repository.WakeSettingsRepository
import com.zelnix.ai.domain.voice.WakePhrases
import com.zelnix.ai.domain.voice.WakeRunnerStatus
import com.zelnix.ai.domain.voice.WakeStartCheck
import com.zelnix.ai.service.AndroidWakeServiceControl
import com.zelnix.ai.service.WakeServiceControl
import com.zelnix.ai.service.WakeStart
import com.zelnix.ai.zelnixApplication
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WakeUiState(
    val status: WakeRunnerStatus = WakeRunnerStatus(),
    val customPhrases: List<String> = emptyList(),
    val phraseInput: String = "",
    val missingPermissions: List<AppPermission> = emptyList(),
    val notice: UiMessage? = null,
    val starting: Boolean = false
) {
    val active: Boolean get() = status.phase != WakeRunnerStatus.Phase.STOPPED
    val activePhrases: List<String> get() = (WakePhrases.DEFAULTS + customPhrases).distinct()
}

class WakeWordViewModel(
    private val wakeSettings: WakeSettingsRepository,
    private val statusFlow: StateFlow<WakeRunnerStatus>,
    private val control: WakeServiceControl,
    private val permissions: PermissionChecker
) : ViewModel() {

    private data class Local(
        val phraseInput: String = "",
        val missing: List<AppPermission>,
        val notice: UiMessage? = null,
        val starting: Boolean = false
    )

    private val local = MutableStateFlow(Local(missing = WakeStartCheck.missing(permissions)))

    init {
        // Any status change means the service reacted, so "starting" is over.
        viewModelScope.launch {
            statusFlow.collect { local.update { it.copy(starting = false) } }
        }
    }

    val uiState: StateFlow<WakeUiState> =
        combine(statusFlow, wakeSettings.settings, local) { status, wake, l ->
            WakeUiState(
                status = status,
                customPhrases = wake.customPhrases,
                phraseInput = l.phraseInput,
                missingPermissions = l.missing,
                notice = l.notice,
                starting = l.starting
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, WakeUiState())

    fun refreshPermissions() {
        local.update { it.copy(missing = WakeStartCheck.missing(permissions)) }
    }

    fun start() {
        if (statusFlow.value.phase != WakeRunnerStatus.Phase.STOPPED || local.value.starting) return
        val missing = WakeStartCheck.missing(permissions)
        if (missing.isNotEmpty()) {
            local.update {
                it.copy(
                    missing = missing,
                    notice = UiMessage(
                        "Allow ${missing.joinToString(" and ") { p -> p.title.lowercase() }} first.",
                        MessageKind.WARNING
                    )
                )
            }
            return
        }
        when (val result = control.start()) {
            WakeStart.Started -> {
                local.update {
                    it.copy(
                        missing = emptyList(),
                        starting = true,
                        notice = UiMessage(
                            "Starting. A notification will show while it listens.",
                            MessageKind.INFO
                        )
                    )
                }
                viewModelScope.launch {
                    delay(START_TIMEOUT_MS)
                    local.update { it.copy(starting = false) }
                }
            }
            is WakeStart.MissingPermissions -> local.update {
                it.copy(
                    missing = result.missing,
                    notice = UiMessage("A permission is missing.", MessageKind.WARNING)
                )
            }
            is WakeStart.NotAllowed -> local.update {
                it.copy(notice = UiMessage(result.message, MessageKind.ERROR))
            }
        }
    }

    fun stop() {
        control.stop()
        local.update {
            it.copy(starting = false, notice = UiMessage("Listening stopped.", MessageKind.INFO))
        }
    }

    fun setPhraseInput(text: String) = local.update { it.copy(phraseInput = text) }

    fun addPhrase() {
        val input = local.value.phraseInput
        viewModelScope.launch {
            when (val result = wakeSettings.addPhrase(input)) {
                is DataResult.Ok -> local.update {
                    it.copy(
                        phraseInput = "",
                        notice = UiMessage("Wake phrase added.", MessageKind.SUCCESS)
                    )
                }
                is DataResult.Failed -> local.update {
                    it.copy(notice = UiMessage(result.message, MessageKind.ERROR))
                }
            }
        }
    }

    fun removePhrase(phrase: String) {
        viewModelScope.launch {
            if (wakeSettings.removePhrase(phrase) is DataResult.Failed) {
                local.update {
                    it.copy(notice = UiMessage("Could not remove that phrase.", MessageKind.ERROR))
                }
            }
        }
    }

    fun dismissNotice() = local.update { it.copy(notice = null) }

    companion object {
        const val START_TIMEOUT_MS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val c = zelnixApplication().container
                WakeWordViewModel(
                    wakeSettings = c.wakeSettingsRepository,
                    statusFlow = c.wakeWordRunner.status,
                    control = AndroidWakeServiceControl(zelnixApplication(), c.permissionChecker),
                    permissions = c.permissionChecker
                )
            }
        }
    }
}
