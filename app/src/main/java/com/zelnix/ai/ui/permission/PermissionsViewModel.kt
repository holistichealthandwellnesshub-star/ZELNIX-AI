package com.zelnix.ai.ui.permission

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.domain.permission.PermissionChecker
import com.zelnix.ai.zelnixApplication
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PermissionsViewModel(private val checker: PermissionChecker) : ViewModel() {

    private val _granted = MutableStateFlow(read())
    val granted: StateFlow<Map<AppPermission, Boolean>> = _granted.asStateFlow()

    /** Re-reads every permission. Call when the screen comes back from Android's dialogs or settings. */
    fun refresh() {
        _granted.value = read()
    }

    private fun read(): Map<AppPermission, Boolean> =
        AppPermission.entries.associateWith { checker.isGranted(it) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { PermissionsViewModel(zelnixApplication().container.permissionChecker) }
        }
    }
}
