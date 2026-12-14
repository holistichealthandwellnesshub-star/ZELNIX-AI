package com.zelnix.ai.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.core.UiMessage
import com.zelnix.ai.data.profile.AndroidDeviceLock
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.domain.profile.DeviceLock
import com.zelnix.ai.domain.profile.ProfileManager
import com.zelnix.ai.zelnixApplication
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val profile: ProfileId? = null,
    val deviceSecure: Boolean = true,
    val working: Boolean = false,
    val message: UiMessage? = null
)

class ProfileViewModel(
    private val profiles: ProfileManager,
    private val deviceLock: DeviceLock
) : ViewModel() {

    private data class Local(
        val deviceSecure: Boolean,
        val working: Boolean = false,
        val message: UiMessage? = null
    )

    private val local = MutableStateFlow(Local(deviceSecure = deviceLock.isSecure()))

    val uiState: StateFlow<ProfileUiState> = combine(profiles.current, local) { profile, l ->
        ProfileUiState(profile, l.deviceSecure, l.working, l.message)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ProfileUiState())

    fun refreshDeviceLock() {
        local.update { it.copy(deviceSecure = deviceLock.isSecure()) }
    }

    fun enterGuest() {
        if (local.value.working) return
        local.update { it.copy(working = true, message = null) }
        viewModelScope.launch { finish(profiles.enterGuest()) }
    }

    /**
     * Switches back to Owner. When the phone has a screen lock, [credentialConfirmed] must be true,
     * so the rule holds even if a screen forgets to ask. The lock state is read again here.
     */
    fun exitGuest(credentialConfirmed: Boolean) {
        if (local.value.working) return
        val secure = deviceLock.isSecure()
        local.update { it.copy(deviceSecure = secure) }
        if (secure && !credentialConfirmed) {
            local.update {
                it.copy(
                    message = UiMessage(
                        "Confirm your screen lock to switch back to Owner mode.",
                        MessageKind.WARNING
                    )
                )
            }
            return
        }
        local.update { it.copy(working = true, message = null) }
        viewModelScope.launch { finish(profiles.exitGuest()) }
    }

    fun credentialNotConfirmed() {
        local.update {
            it.copy(
                message = UiMessage(
                    "Your screen lock was not confirmed, so you are still in guest mode.",
                    MessageKind.INFO
                )
            )
        }
    }

    fun credentialUnavailable() {
        local.update {
            it.copy(
                message = UiMessage(
                    "Could not open the screen-lock check, so you are still in guest mode.",
                    MessageKind.ERROR
                )
            )
        }
    }

    fun dismissMessage() = local.update { it.copy(message = null) }

    private fun finish(result: DataResult<Unit>) {
        local.update {
            it.copy(
                working = false,
                message = (result as? DataResult.Failed)?.let { failed ->
                    UiMessage(failed.message, MessageKind.ERROR)
                }
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = zelnixApplication()
                ProfileViewModel(app.container.profileManager, AndroidDeviceLock(app))
            }
        }
    }
}
