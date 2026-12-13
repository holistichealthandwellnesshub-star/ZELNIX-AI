package com.zelnix.ai.ui.dashboard

import androidx.lifecycle.ViewModel
import com.zelnix.ai.core.FeatureStatus
import com.zelnix.ai.registry.FeatureRegistry
import java.time.LocalTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DashboardUiState(
    val greeting: String,
    val totalFeatures: Int,
    val implementedCount: Int,
    val partialCount: Int,
    val needsSetupCount: Int,
    val plannedCount: Int
)

/**
 * Phase 1 ViewModel. It reads only the static feature registry, so the numbers
 * shown on the dashboard are the real registry counts, not invented values.
 */
class DashboardViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(buildState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private fun buildState(): DashboardUiState {
        val all = FeatureRegistry.all
        return DashboardUiState(
            greeting = greetingFor(LocalTime.now().hour),
            totalFeatures = all.size,
            implementedCount = all.count { it.status == FeatureStatus.IMPLEMENTED },
            partialCount = all.count { it.status == FeatureStatus.PARTIAL },
            needsSetupCount = all.count {
                it.status == FeatureStatus.REQUIRES_CONFIGURATION ||
                    it.status == FeatureStatus.REQUIRES_PERMISSION ||
                    it.status == FeatureStatus.EXTERNAL_DEPENDENCY
            },
            plannedCount = all.count { it.status == FeatureStatus.PLANNED }
        )
    }

    private fun greetingFor(hour: Int): String = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Hello"
    }
}
