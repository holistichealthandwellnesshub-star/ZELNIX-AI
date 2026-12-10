package com.zelnix.ai.ui.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.zelnix.ai.designsystem.components.SectionHeader
import com.zelnix.ai.designsystem.components.ZelnixScreen
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.registry.FeatureRegistry
import com.zelnix.ai.ui.common.FeatureTileGrid
import com.zelnix.ai.ui.dashboard.DashboardLayout

/**
 * Settings dashboard: five sections in a two-column grid.
 * Every tile opens the detail screen of its feature system.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenFeature: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    ZelnixScreen(
        title = "ZELNIX AI Settings",
        modifier = modifier,
        onBack = onBack
    ) {
        Text(
            text = "Each tile shows its real implementation status.",
            style = MaterialTheme.typography.bodyMedium,
            color = ZelnixColors.TextSecondary
        )

        DashboardLayout.sections.forEach { section ->
            SectionHeader(title = section.title)
            FeatureTileGrid(
                tiles = section.tiles.mapNotNull { tile ->
                    FeatureRegistry.find(tile.featureId)?.let { tile.title to it }
                },
                onTileClick = { onOpenFeature(it.id) }
            )
        }
        Spacer(modifier = Modifier.height(ZelnixSpacing.XXL))
    }
}
