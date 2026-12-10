package com.zelnix.ai.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.zelnix.ai.designsystem.theme.ZelnixColors

enum class ZelnixButtonStyle { Primary, Secondary }

/**
 * Standard ZELNIX button. A button must only be shown when it performs a real
 * action, and the caller supplies that action through [onClick].
 */
@Composable
fun ZelnixButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: ZelnixButtonStyle = ZelnixButtonStyle.Primary,
    icon: ImageVector? = null
) {
    val sized = modifier.heightIn(min = 48.dp)
    when (style) {
        ZelnixButtonStyle.Primary -> Button(
            onClick = onClick,
            modifier = sized,
            enabled = enabled,
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = ZelnixColors.Cyan,
                contentColor = ZelnixColors.TextOnAccent,
                disabledContainerColor = ZelnixColors.CardElevated,
                disabledContentColor = ZelnixColors.Neutral
            )
        ) {
            ButtonLabel(text = text, icon = icon)
        }

        ZelnixButtonStyle.Secondary -> OutlinedButton(
            onClick = onClick,
            modifier = sized,
            enabled = enabled,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(
                1.dp,
                if (enabled) ZelnixColors.Cyan else ZelnixColors.Border
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = ZelnixColors.Cyan,
                disabledContentColor = ZelnixColors.Neutral
            )
        ) {
            ButtonLabel(text = text, icon = icon)
        }
    }
}

@Composable
private fun RowScope.ButtonLabel(text: String, icon: ImageVector?) {
    if (icon != null) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
    }
    Text(text = text, style = MaterialTheme.typography.labelLarge)
}
