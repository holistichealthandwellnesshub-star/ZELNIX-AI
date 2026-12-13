package com.zelnix.ai.designsystem.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.zelnix.ai.designsystem.theme.ZelnixColors

/** Confirmation for destructive actions. The confirm label is shown in the error color. */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZelnixColors.CardElevated,
        titleContentColor = ZelnixColors.TextPrimary,
        textContentColor = ZelnixColors.TextSecondary,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmLabel, color = ZelnixColors.Error) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = ZelnixColors.Cyan) }
        }
    )
}

/** Single-line text input dialog, used for renaming. */
@Composable
fun TextInputDialog(
    title: String,
    label: String,
    initialValue: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZelnixColors.CardElevated,
        titleContentColor = ZelnixColors.TextPrimary,
        title = { Text(title) },
        text = {
            ZelnixTextField(
                value = value,
                onValueChange = { value = it },
                label = label,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value) }, enabled = value.isNotBlank()) {
                Text(confirmLabel, color = ZelnixColors.Cyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = ZelnixColors.TextSecondary) }
        }
    )
}
