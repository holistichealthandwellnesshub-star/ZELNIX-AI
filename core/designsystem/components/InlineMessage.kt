package com.zelnix.ai.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.core.UiMessage
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing

/**
 * Result or status message. The icon shape differs per kind, so meaning does not rely on color
 * alone. It is announced politely by screen readers when it appears.
 */
@Composable
fun InlineMessage(
    text: String,
    kind: MessageKind,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null
) {
    val color = when (kind) {
        MessageKind.SUCCESS -> ZelnixColors.Success
        MessageKind.ERROR -> ZelnixColors.Error
        MessageKind.WARNING -> ZelnixColors.Warning
        MessageKind.INFO -> ZelnixColors.Info
    }
    val icon = when (kind) {
        MessageKind.SUCCESS -> Icons.Filled.CheckCircle
        MessageKind.ERROR -> Icons.Filled.Error
        MessageKind.WARNING -> Icons.Filled.Warning
        MessageKind.INFO -> Icons.Filled.Info
    }
    val shape = MaterialTheme.shapes.small
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(color.copy(alpha = 0.10f), shape)
            .border(1.dp, color.copy(alpha = 0.35f), shape)
            .padding(ZelnixSpacing.M)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(ZelnixSpacing.M))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = ZelnixColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        if (onDismiss != null) {
            TextButton(onClick = onDismiss) {
                Text("Dismiss", color = ZelnixColors.Cyan)
            }
        }
    }
}

@Composable
fun InlineMessage(
    message: UiMessage,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null
) = InlineMessage(message.text, message.kind, modifier, onDismiss)
