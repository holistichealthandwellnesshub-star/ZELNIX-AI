package com.zelnix.ai.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.domain.profile.ProfileManager
import com.zelnix.ai.zelnixApplication
import kotlinx.coroutines.flow.StateFlow

/** Exposes the active profile to the navigation host. Null while the saved profile is being read. */
class AppViewModel(profiles: ProfileManager) : ViewModel() {

    val profile: StateFlow<ProfileId?> = profiles.current

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { AppViewModel(zelnixApplication().container.profileManager) }
        }
    }
}
