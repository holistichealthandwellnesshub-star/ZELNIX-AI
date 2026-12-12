package com.zelnix.ai.ui.feature

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zelnix.ai.core.FeatureStatus
import com.zelnix.ai.designsystem.components.FeatureStatusChip
import com.zelnix.ai.designsystem.components.ZelnixCard
import com.zelnix.ai.designsystem.components.ZelnixIconBadge
import com.zelnix.ai.designsystem.components.ZelnixScreen
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.ui.common.featureIcon

/**
 * Detail screen for one feature system. It shows only true information: description,
 * defined scope, group, roadmap phase, status and the note on what works. It has no
 * controls of its own; working features have their own screens.
 */
@Composable
fun FeatureDetailScreen(
    featureId: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: FeatureDetailViewModel = viewModel(
        factory = remember(featureId) { FeatureDetailViewModel.factory(featureId) }
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val feature = state.feature

    if (feature == null) {
        ZelnixScreen(title = "Feature not found", modifier = modifier, onBack = onBack) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.L))
            Text(
                text = "No feature with number $featureId exists in the registry.",
                style = MaterialTheme.typography.bodyLarge,
                color = ZelnixColors.Error
            )
        }
        return
    }

    ZelnixScreen(title = feature.title, modifier = modifier, onBack = onBack) {
        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ZelnixIconBadge(
                icon = featureIcon(feature.id),
                badgeSize = 56.dp,
                iconSize = 30.dp
            )
            Spacer(modifier = Modifier.width(ZelnixSpacing.L))
            Text(
                text = "Feature system #${feature.id}",
                style = MaterialTheme.typography.labelMedium,
                color = ZelnixColors.TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        Text(
            text = feature.summary,
            style = MaterialTheme.typography.bodyLarge,
            color = ZelnixColors.TextPrimary
        )

        Spacer(modifier = Modifier.height(ZelnixSpacing.XL))
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Implementation status",
                style = MaterialTheme.typography.titleMedium,
                color = ZelnixColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            FeatureStatusChip(status = feature.status)
            Text(
                text = statusExplanation(feature.status, feature.phase),
                style = MaterialTheme.typography.bodyMedium,
                color = ZelnixColors.TextSecondary,
                modifier = Modifier.padding(top = ZelnixSpacing.M)
            )
            feature.note?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZelnixColors.TextPrimary,
                    modifier = Modifier.padding(top = ZelnixSpacing.M)
                )
            }
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.M))
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Group",
                style = MaterialTheme.typography.labelMedium,
                color = ZelnixColors.TextSecondary
            )
            Text(
                text = feature.group.label,
                style = MaterialTheme.typography.bodyLarge,
                color = ZelnixColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            Text(
                text = "Roadmap phase",
                style = MaterialTheme.typography.labelMedium,
                color = ZelnixColors.TextSecondary
            )
            Text(
                text = "Phase ${feature.phase}",
                style = MaterialTheme.typography.bodyLarge,
                color = ZelnixColors.TextPrimary
            )
        }

        if (state.subfeatures.isNotEmpty()) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            ZelnixCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Defined scope (${state.subfeatures.size} items)",
                    style = MaterialTheme.typography.titleMedium,
                    color = ZelnixColors.TextPrimary
                )
                Text(
                    text = "Taken from the master specification. The status above applies " +
                        "to the feature as a whole; individual items are not tracked yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZelnixColors.TextSecondary,
                    modifier = Modifier.padding(top = ZelnixSpacing.XS)
                )
                Spacer(modifier = Modifier.height(ZelnixSpacing.S))
                state.subfeatures.forEach { item ->
                    Text(
                        text = "• $item",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZelnixColors.TextPrimary,
                        modifier = Modifier.padding(top = ZelnixSpacing.XS)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(ZelnixSpacing.XXL))
    }
}

private fun statusExplanation(status: FeatureStatus, phase: Int): String = when (status) {
    FeatureStatus.PLANNED ->
        "Not built yet. This feature is scheduled for Phase $phase. Nothing on this screen is functional."
    FeatureStatus.PARTIAL ->
        "Part of this feature is built. The note below says what works and what does not."
    FeatureStatus.IMPLEMENTED ->
        "This feature is built and verified."
    FeatureStatus.REQUIRES_CONFIGURATION ->
        "Built, but needs configuration before it works."
    FeatureStatus.REQUIRES_PERMISSION ->
        "Built, but needs an Android permission before it works."
    FeatureStatus.EXTERNAL_DEPENDENCY ->
        "Built, but depends on an external app or service."
}
