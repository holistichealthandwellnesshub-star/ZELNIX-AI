package com.zelnix.ai.ui.orb

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zelnix.ai.core.FeatureStatus
import com.zelnix.ai.designsystem.components.FeatureStatusChip
import com.zelnix.ai.designsystem.components.SectionHeader
import com.zelnix.ai.designsystem.components.ZelnixCard
import com.zelnix.ai.designsystem.components.ZelnixScreen
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing

/**
 * Phase 1 assistant screen: the Orb and a visual state preview.
 *
 * There is no microphone, AI provider or speech here yet. The state selector
 * only changes the Orb's animation, and the screen says so.
 */
@Composable
fun AssistantScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var state by rememberSaveable { mutableStateOf(OrbState.IDLE) }

    ZelnixScreen(
        title = "ZELNIX AI Assistant",
        modifier = modifier,
        onBack = onBack
    ) {
        Spacer(modifier = Modifier.height(ZelnixSpacing.XL))
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            ZelnixOrb(state = state)
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        Text(
            text = state.label,
            style = MaterialTheme.typography.headlineMedium,
            color = ZelnixColors.TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = state.description,
            style = MaterialTheme.typography.bodyMedium,
            color = ZelnixColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(ZelnixSpacing.XL))
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            FeatureStatusChip(status = FeatureStatus.PARTIAL)
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            Text(
                text = "Visual preview only. No microphone, AI provider or speech is " +
                    "connected yet, so the Orb does not react to anything real. " +
                    "Voice arrives in Phase 3 and AI providers in Phase 2.",
                style = MaterialTheme.typography.bodyMedium,
                color = ZelnixColors.TextSecondary
            )
        }

        SectionHeader(title = "Preview orb state")
        Column(verticalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)) {
            OrbState.entries.chunked(3).forEach { rowStates ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)
                ) {
                    rowStates.forEach { option ->
                        OrbStateChoice(
                            label = option.label,
                            selected = option == state,
                            onClick = { state = option },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(ZelnixSpacing.XXL))
    }
}

@Composable
private fun OrbStateChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) ZelnixColors.Cyan.copy(alpha = 0.18f) else ZelnixColors.Card)
            .border(1.dp, if (selected) ZelnixColors.Cyan else ZelnixColors.Border, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) ZelnixColors.Cyan else ZelnixColors.TextPrimary
        )
    }
}
