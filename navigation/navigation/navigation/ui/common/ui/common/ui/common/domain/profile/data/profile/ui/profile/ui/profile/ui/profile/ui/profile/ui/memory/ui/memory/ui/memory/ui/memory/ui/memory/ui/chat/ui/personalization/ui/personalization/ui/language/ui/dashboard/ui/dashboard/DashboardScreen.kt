package com.zelnix.ai.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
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
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.ui.common.FeatureTileGrid

/** Main ZELNIX AI dashboard. */
@Composable
fun DashboardScreen(
    onOpenSettings: () -> Unit,
    onOpenFeature: (Int) -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isGuest = state.identity.profile == ProfileId.GUEST

    // Keys can change on another screen, so re-read the status whenever this screen returns.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshAiStatus() }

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
            text = greetingWithName(state.greeting, state.identity.name),
            style = MaterialTheme.typography.headlineLarge,
            color = ZelnixColors.TextPrimary
        )
        Text(
            text = "Your personal AI platform is being built phase by phase.",
            style = MaterialTheme.typography.bodyMedium,
            color = ZelnixColors.TextSecondary,
            modifier = Modifier.padding(top = ZelnixSpacing.XS)
        )

        if (isGuest) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.L))
            ZelnixCard(modifier = Modifier.fillMaxWidth()) {
                StatusChip(label = "Guest mode", color = ZelnixColors.Warning)
                Text(
                    text = "Your chats, notes and preferences are hidden. This guest session is " +
                        "deleted when guest mode ends.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZelnixColors.TextSecondary,
                    modifier = Modifier.padding(top = ZelnixSpacing.S)
                )
                Spacer(modifier = Modifier.height(ZelnixSpacing.M))
                ZelnixButton(
                    text = "Switch back to Owner",
                    onClick = onOpenProfile,
                    style = ZelnixButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        val ai = state.aiStatus
        Row(horizontalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)) {
            when {
                !state.aiStatusChecked ->
                    StatusChip(label = "AI provider: checking", color = ZelnixColors.Neutral)
                ai == null ->
                    StatusChip(label = "AI provider: status unavailable", color = ZelnixColors.Warning)
                !ai.hasKey ->
                    StatusChip(label = "${ai.providerName}: no API key", color = ZelnixColors.Warning)
                else ->
                    StatusChip(label = "${ai.providerName}: key saved", color = ZelnixColors.Info)
            }
        }
        if (!isGuest && state.aiStatusChecked && (ai == null || !ai.hasKey)) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            ZelnixButton(
                text = "Set up AI provider",
                onClick = onOpenAiSettings,
                style = ZelnixButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth()
            )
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

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        ZelnixButton(
            text = "Open assistant",
            onClick = onOpenAssistant,
            icon = Icons.Filled.AutoAwesome,
            modifier = Modifier.fillMaxWidth()
        )

        state.sections.firstOrNull()?.let { section ->
            SectionHeader(title = section.title)
            FeatureTileGrid(
                tiles = section.tiles.map { it.title to it.feature },
                onTileClick = { onOpenFeature(it.id) }
            )
        }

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
