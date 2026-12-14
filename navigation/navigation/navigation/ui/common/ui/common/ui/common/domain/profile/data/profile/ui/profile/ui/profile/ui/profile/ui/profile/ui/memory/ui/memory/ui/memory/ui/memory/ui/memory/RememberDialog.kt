package com.zelnix.ai.ui.memory

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.zelnix.ai.designsystem.components.ZelnixSwitchRow
import com.zelnix.ai.designsystem.theme.ZelnixColors

/** The "Remember this" form, shown from a chat. */
@Composable
fun RememberDialog(state: RememberUiState, viewModel: RememberViewModel) {
    if (!state.open) return
    MemoryEditorDialog(
        title = "Remember this",
        text = state.text,
        category = state.category,
        error = state.error,
        onTextChange = viewModel::setText,
        onCategoryChange = viewModel::setCategory,
        onSave = viewModel::save,
        onDismiss = viewModel::dismiss,
        extra = {
            if (state.shortened) {
                Text(
                    text = "The message was shortened to fit. Edit it before saving if you like.",
                    style = MaterialTheme.typography.labelMedium,
                    color = ZelnixColors.Warning
                )
            }
            ZelnixSwitchRow(
                title = "This chat only",
                description = if (state.canBeSessionOnly) {
                    "Only used in this chat, and deleted with it."
                } else {
                    "Send a message first to save a note for this chat."
                },
                checked = state.sessionOnly,
                onCheckedChange = viewModel::setSessionOnly,
                enabled = state.canBeSessionOnly
            )
        }
    )
}
