package com.zelnix.ai.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zelnix.ai.designsystem.components.SectionHeader
import com.zelnix.ai.designsystem.components.StatusChip
import com.zelnix.ai.designsystem.components.ZelnixButton
import com.zelnix.ai.designsystem.components.ZelnixButtonStyle
import com.zelnix.ai.designsystem.components.ZelnixCard
import com.zelnix.ai.designsystem.components.ZelnixLogo
import com.zelnix.ai.designsystem.components.ZelnixScreen
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.registry.FeatureRegistry
import com.zelnix.ai.ui.common.FeatureTileGrid

/**
 * Main ZELNIX AI dashboard.
 *
 * [onOpenAssistant] is nullable on purpose: the button is shown only when the
 * assistant screen exists in the navigation graph (added in Batch 7).
 */
@Composable
fun DashboardScreen(
    onOpenSettings: () -> Unit,
    onOpenFeature: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onOpenAssistant: (() -> Unit)? = null,
    viewModel: DashboardViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ZelnixScreen(
        title = "ZELNIX AI",
        modifier = modifier,
        leading = { ZelnixLogo(logoSize = 36.dp) },
        actions = {
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Open settings",
                    tint = ZelnixColors.Mint
                )
            }
        }
    ) {
        Spacer(modifier = Modifier.height(ZelnixSpacing.S))
        Text(
            text = state.greeting,
            style = MaterialTheme.typography.headlineLarge,
            color = ZelnixColors.TextPrimary
        )
        Text(
            text = "Your personal AI platform is being built phase by phase.",
            style = MaterialTheme.typography.bodyMedium,
            color = ZelnixColors.TextSecondary,
            modifier = Modifier.padding(top = ZelnixSpacing.XS)
        )

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        Row(horizontalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)) {
            StatusChip(label = "AI provider: not configured", color = ZelnixColors.Warning)
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Build status",
                style = MaterialTheme.typography.titleMedium,
                color = ZelnixColors.TextPrimary
            )
            Text(
                text = "${state.implementedCount} implemented, " +
                    "${state.partialCount} partial, " +
                    "${state.needsSetupCount} need setup, " +
                    "${state.plannedCount} planned of ${state.totalFeatures} feature systems.",
                style = MaterialTheme.typography.bodyMedium,
                color = ZelnixColors.TextSecondary,
                modifier = Modifier.padding(top = ZelnixSpacing.XS)
            )
        }

        if (onOpenAssistant != null) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.L))
            ZelnixButton(
                text = "Open assistant",
                onClick = onOpenAssistant,
                icon = Icons.Filled.AutoAwesome,
                modifier = Modifier.fillMaxWidth()
            )
        }

        val quickAccess = DashboardLayout.sections.first()
        SectionHeader(title = quickAccess.title)
        FeatureTileGrid(
            tiles = quickAccess.tiles.mapNotNull { tile ->
                FeatureRegistry.find(tile.featureId)?.let { tile.title to it }
            },
            onTileClick = { onOpenFeature(it.id) }
        )

        Spacer(modifier = Modifier.height(ZelnixSpacing.XL))
        ZelnixButton(
            text = "All settings and tools",
            onClick = onOpenSettings,
            style = ZelnixButtonStyle.Secondary,
            icon = Icons.Filled.Settings,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(ZelnixSpacing.XXL))
    }
}
