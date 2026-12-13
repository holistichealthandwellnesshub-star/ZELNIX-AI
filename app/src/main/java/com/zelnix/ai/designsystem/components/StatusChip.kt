package com.zelnix.ai.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zelnix.ai.core.FeatureStatus
import com.zelnix.ai.designsystem.theme.ZelnixColors

/** Generic status indicator: colored dot plus a text label. */
@Composable
fun StatusChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.14f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color
        )
    }
}

/** Status chip driven by the master-prompt [FeatureStatus] values. */
@Composable
fun FeatureStatusChip(
    status: FeatureStatus,
    modifier: Modifier = Modifier
) {
    StatusChip(
        label = status.label,
        color = status.chipColor(),
        modifier = modifier
    )
}

private fun FeatureStatus.chipColor(): Color = when (this) {
    FeatureStatus.IMPLEMENTED -> ZelnixColors.Success
    FeatureStatus.PARTIAL -> ZelnixColors.Warning
    FeatureStatus.REQUIRES_CONFIGURATION -> ZelnixColors.Warning
    FeatureStatus.REQUIRES_PERMISSION -> ZelnixColors.Warning
    FeatureStatus.EXTERNAL_DEPENDENCY -> ZelnixColors.Info
    FeatureStatus.PLANNED -> ZelnixColors.Neutral
}
