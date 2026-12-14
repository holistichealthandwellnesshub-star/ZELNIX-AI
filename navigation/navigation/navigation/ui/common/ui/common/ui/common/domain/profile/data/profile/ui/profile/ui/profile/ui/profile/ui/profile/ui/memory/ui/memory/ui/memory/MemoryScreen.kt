package com.zelnix.ai.ui.memory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.designsystem.components.ConfirmDialog
import com.zelnix.ai.designsystem.components.InlineMessage
import com.zelnix.ai.designsystem.components.StatusChip
import com.zelnix.ai.designsystem.components.ZelnixButton
import com.zelnix.ai.designsystem.components.ZelnixButtonStyle
import com.zelnix.ai.designsystem.components.ZelnixCard
import com.zelnix.ai.designsystem.components.ZelnixFixedScreen
import com.zelnix.ai.designsystem.components.ZelnixSwitchRow
import com.zelnix.ai.designsystem.components.ZelnixTextField
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.domain.memory.MemoryRules
import com.zelnix.ai.domain.model.memory.MemoryItem
import com.zelnix.ai.ui.common.FeatureInfoLinks

/** Notes you asked ZELNIX AI to remember. The assistant never saves anything on its own. */
@Composable
fun MemoryScreen(
    onBack: () -> Unit,
    onOpenFeatureInfo: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MemoryViewModel = viewModel(factory = MemoryViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var deleting by remember { mutableStateOf<MemoryItem?>(null) }
    var clearing by remember { mutableStateOf(false) }

    state.editor?.let { editor ->
        MemoryEditorDialog(
            title = if (editor.isNew) "Add a note" else "Edit note",
            text = editor.text,
            category = editor.category,
            error = editor.error,
            onTextChange = viewModel::setEditorText,
            onCategoryChange = viewModel::setEditorCategory,
            onSave = viewModel::saveEditor,
            onDismiss = viewModel::closeEditor
        )
    }
    deleting?.let { item ->
        ConfirmDialog(
            title = "Delete this note?",
            text = "\"${item.content.take(80)}\" will be deleted from this device.",
            confirmLabel = "Delete",
            onConfirm = {
                viewModel.delete(item.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
    if (clearing) {
        ConfirmDialog(
            title = "Delete all notes?",
            text = "Every saved note will be deleted from this device. This cannot be undone.",
            confirmLabel = "Delete all",
            onConfirm = {
                viewModel.deleteAll()
                clearing = false
            },
            onDismiss = { clearing = false }
        )
    }

    ZelnixFixedScreen(
        title = "Memory",
        modifier = modifier,
        onBack = onBack,
        actions = {
            IconButton(onClick = viewModel::openAdd) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add a note",
                    tint = ZelnixColors.Mint
                )
            }
        }
    ) {
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            ZelnixSwitchRow(
                title = "Use memory",
                description = "When on, your saved notes are sent to your AI provider with every " +
                    "message, including voice messages. When off, nothing is sent, but you can " +
                    "still view, edit and delete notes. You decide what is saved: the assistant " +
                    "never saves anything on its own.",
                checked = state.enabled,
                onCheckedChange = viewModel::setEnabled
            )
        }

        state.message?.let {
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            InlineMessage(it, onDismiss = viewModel::dismissMessage)
        }
        if (state.loadFailed) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            InlineMessage("Could not read your notes from storage.", MessageKind.ERROR)
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.S))
        ZelnixTextField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            label = "Search notes",
            leadingIcon = Icons.Filled.Search,
            modifier = Modifier.fillMaxWidth()
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ZelnixSpacing.S),
            contentPadding = PaddingValues(vertical = ZelnixSpacing.M)
        ) {
            item(key = "count") {
                Text(
                    text = "${state.total} of ${MemoryRules.MAX_COUNT} notes saved",
                    style = MaterialTheme.typography.labelMedium,
                    color = ZelnixColors.TextSecondary
                )
            }
            if (state.items.isEmpty() && !state.loading && !state.loadFailed) {
                item(key = "empty") {
                    Text(
                        text = if (state.query.isBlank()) {
                            "No notes yet. Tap + to add one, or tap the bookmark under any chat message."
                        } else {
                            "No notes match your search."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZelnixColors.TextSecondary
                    )
                }
            }
            items(state.items, key = { it.id }) { item ->
                MemoryRow(
                    item = item,
                    onEdit = { viewModel.openEdit(item) },
                    onDelete = { deleting = item }
                )
            }
            item(key = "footer") {
                Column(verticalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)) {
                    Spacer(modifier = Modifier.height(ZelnixSpacing.S))
                    Text(
                        text = "Notes are stored on this device without encryption. Do not save " +
                            "passwords, PINs or keys: they would be sent to your AI provider.",
                        style = MaterialTheme.typography.labelMedium,
                        color = ZelnixColors.TextSecondary
                    )
                    FeatureInfoLinks(featureIds = listOf(15), onOpen = onOpenFeatureInfo)
                    if (state.total > 0 && state.query.isBlank()) {
                        ZelnixButton(
                            text = "Delete all notes",
                            onClick = { clearing = true },
                            style = ZelnixButtonStyle.Secondary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryRow(item: MemoryItem, onEdit: () -> Unit, onDelete: () -> Unit) {
    ZelnixCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = ZelnixSpacing.L,
            top = ZelnixSpacing.M,
            end = ZelnixSpacing.S,
            bottom = ZelnixSpacing.S
        )
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)) {
            StatusChip(label = item.category.label, color = ZelnixColors.Cyan)
            if (item.isSession) StatusChip(label = "This chat only", color = ZelnixColors.Mint)
        }
        Text(
            text = item.content,
            style = MaterialTheme.typography.bodyLarge,
            color = ZelnixColors.TextPrimary,
            modifier = Modifier.padding(top = ZelnixSpacing.S, end = ZelnixSpacing.M)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Edit note: ${item.content.take(40)}",
                    tint = ZelnixColors.TextSecondary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete note: ${item.content.take(40)}",
                    tint = ZelnixColors.TextSecondary
                )
            }
        }
    }
}
