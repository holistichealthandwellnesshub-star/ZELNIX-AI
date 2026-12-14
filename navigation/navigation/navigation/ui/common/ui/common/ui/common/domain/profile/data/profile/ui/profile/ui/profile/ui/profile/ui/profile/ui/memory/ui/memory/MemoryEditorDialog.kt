package com.zelnix.ai.ui.memory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.zelnix.ai.designsystem.components.ZelnixTextField
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.domain.memory.MemoryRules
import com.zelnix.ai.domain.model.memory.MemoryCategory
import com.zelnix.ai.ui.common.ChoiceGrid

/** Add or edit a note. [extra] adds more controls under the text field. */
@Composable
fun MemoryEditorDialog(
    title: String,
    text: String,
    category: MemoryCategory,
    error: String?,
    onTextChange: (String) -> Unit,
    onCategoryChange: (MemoryCategory) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    extra: (@Composable () -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZelnixColors.CardElevated,
        titleContentColor = ZelnixColors.TextPrimary,
        title = { Text(title) },
        text = {
            Column(
                modifier = modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(ZelnixSpacing.M)
            ) {
                ChoiceGrid(
                    options = MemoryCategory.entries,
                    selected = category,
                    label = { it.label },
                    onSelect = onCategoryChange
                )
                Text(
                    text = category.description,
                    style = MaterialTheme.typography.labelMedium,
                    color = ZelnixColors.TextSecondary
                )
                ZelnixTextField(
                    value = text,
                    onValueChange = onTextChange,
                    label = "Note",
                    singleLine = false,
                    maxLines = 6,
                    supportingText = "${text.length} / ${MemoryRules.MAX_LENGTH}",
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZelnixColors.Error
                    )
                }
                extra?.invoke()
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = text.isNotBlank()) {
                Text("Save", color = ZelnixColors.Cyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = ZelnixColors.TextSecondary) }
        }
    )
}
