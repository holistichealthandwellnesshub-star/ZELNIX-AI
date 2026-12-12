package com.zelnix.ai.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zelnix.ai.core.FeatureStatus
import com.zelnix.ai.domain.ai.AiStatusReader
import com.zelnix.ai.domain.ai.AiStatusSource
import com.zelnix.ai.domain.model.FeatureDefinition
import com.zelnix.ai.domain.model.ai.AiStatus
import com.zelnix.ai.domain.repository.FeatureRepository
import com.zelnix.ai.zelnixApplication
import java.time.LocalTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardTileUi(val title: String, val feature: FeatureDefinition)

data class DashboardSectionUi(val title: String, val tiles: List<DashboardTileUi>)

data class DashboardUiState(
    val greeting: String,
    val totalFeatures: Int,
    val implementedCount: Int,
    val partialCount: Int,
    val needsSetupCount: Int,
    val plannedCount: Int,
    val sections: List<DashboardSectionUi>,
    val aiStatus: AiStatus? = null,
    val aiStatusChecked: Boolean = false
)

internal fun greetingForHour(hour: Int): String = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Hello"
}

/**
 * Used by both the dashboard and the settings screen, which render the same layout.
 * All numbers come from the repository, and the AI status from the real settings and key store.
 */
class DashboardViewModel(
    private val repository: FeatureRepository,
    private val aiStatusSource: AiStatusSource,
    private val hourProvider: () -> Int = { LocalTime.now().hour }
) : ViewModel() {

    private val _uiState = MutableStateFlow(buildState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    /** Re-reads the provider status. The dashboard calls this every time it comes to the front. */
    fun refreshAiStatus() {
        viewModelScope.launch {
            val status = aiStatusSource.read()
            _uiState.update { it.copy(aiStatus = status, aiStatusChecked = true) }
        }
    }

    private fun buildState(): DashboardUiState {
        val all = repository.getAll()
        val sections = DashboardLayout.sections.map { section ->
            DashboardSectionUi(
                title = section.title,
                tiles = section.tiles.mapNotNull { tile ->
                    repository.find(tile.featureId)?.let { DashboardTileUi(tile.title, it) }
                }
            )
        }
        val needsSetup = setOf(
            FeatureStatus.REQUIRES_CONFIGURATION,
            FeatureStatus.REQUIRES_PERMISSION,
            FeatureStatus.EXTERNAL_DEPENDENCY
        )
        return DashboardUiState(
            greeting = greetingForHour(hourProvider()),
            totalFeatures = all.size,
            implementedCount = all.count { it.status == FeatureStatus.IMPLEMENTED },
            partialCount = all.count { it.status == FeatureStatus.PARTIAL },
            needsSetupCount = all.count { it.status in needsSetup },
            plannedCount = all.count { it.status == FeatureStatus.PLANNED },
            sections = sections
        )
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = zelnixApplication().container
                DashboardViewModel(
                    repository = container.featureRepository,
                    aiStatusSource = AiStatusReader(container.aiRouter, container.aiSettingsRepository)
                )
            }
        }
    }
}
