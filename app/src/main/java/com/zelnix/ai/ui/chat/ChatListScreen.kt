package com.zelnix.ai.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.designsystem.components.ConfirmDialog
import com.zelnix.ai.designsystem.components.InlineMessage
import com.zelnix.ai.designsystem.components.TextInputDialog
import com.zelnix.ai.designsystem.components.ZelnixButton
import com.zelnix.ai.designsystem.components.ZelnixButtonStyle
import com.zelnix.ai.designsystem.components.ZelnixCard
import com.zelnix.ai.designsystem.components.ZelnixFixedScreen
import com.zelnix.ai.designsystem.components.ZelnixTextField
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.domain.model.chat.ChatSession
import com.zelnix.ai.ui.common.formatTimestamp

/** Chat history with search, rename and delete. [onOpenChat] receives null for a new chat. */
@Composable
fun ChatListScreen(
    onBack: () -> Unit,
    onOpenChat: (Long?) -> Unit,
    onOpenFeatureInfo: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChatListViewModel = viewModel(factory = ChatListViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var renaming by remember { mutableStateOf<ChatSession?>(null) }
    var deleting by remember { mutableStateOf<ChatSession?>(null) }
    var deletingAll by remember { mutableStateOf(false) }

    renaming?.let { chat ->
        TextInputDialog(
            title = "Rename chat",
            label = "Title",
            initialValue = chat.title,
            confirmLabel = "Rename",
            onConfirm = {
                viewModel.rename(chat.id, it)
                renaming = null
            },
            onDismiss = { renaming = null }
        )
    }
    deleting?.let { chat ->
        ConfirmDialog(
            title = "Delete this chat?",
            text = "\"${chat.title}\" and all its messages will be deleted from this device.",
            confirmLabel = "Delete",
            onConfirm = {
                viewModel.delete(chat.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
    if (deletingAll) {
        ConfirmDialog(
            title = "Delete all chats?",
            text = "Every chat and message will be deleted from this device. This cannot be undone.",
            confirmLabel = "Delete all",
            onConfirm = {
                viewModel.deleteAll()
                deletingAll = false
            },
            onDismiss = { deletingAll = false }
        )
    }

    ZelnixFixedScreen(
        title = "Chats",
        modifier = modifier,
        onBack = onBack,
        actions = {
            IconButton(onClick = { onOpenChat(null) }) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "New chat",
                    tint = ZelnixColors.Mint
                )
            }
        }
    ) {
        ZelnixTextField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            label = "Search chats",
            leadingIcon = Icons.Filled.Search,
            modifier = Modifier.fillMaxWidth()
        )
        state.message?.let {
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            InlineMessage(it, onDismiss = viewModel::dismissMessage)
        }
        if (state.loadFailed) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            InlineMessage("Could not read your chats from storage.", MessageKind.ERROR)
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ZelnixSpacing.S),
            contentPadding = PaddingValues(vertical = ZelnixSpacing.M)
        ) {
            if (state.chats.isEmpty() && !state.loading && !state.loadFailed) {
                item(key = "empty") {
                    Text(
                        text = if (state.query.isBlank()) {
                            "No chats yet. Tap + to start one."
                        } else {
                            "No chats match your search."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZelnixColors.TextSecondary
                    )
                }
            }
            items(state.chats, key = { it.id }) { chat ->
                ChatRow(
                    chat = chat,
                    time = formatTimestamp(context, chat.updatedAt),
                    onOpen = { onOpenChat(chat.id) },
                    onRename = { renaming = chat },
                    onDelete = { deleting = chat }
                )
            }
            item(key = "footer") {
                Column {
                    Spacer(modifier = Modifier.height(ZelnixSpacing.S))
                    Text(
                        text = "Messages are stored on this device (not encrypted by this app) " +
                            "and sent to your selected AI provider when you chat.",
                        style = MaterialTheme.typography.labelMedium,
                        color = ZelnixColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(ZelnixSpacing.M))
                    ZelnixButton(
                        text = "Status and scope",
                        onClick = onOpenFeatureInfo,
                        style = ZelnixButtonStyle.Secondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (state.chats.isNotEmpty() && state.query.isBlank()) {
                        Spacer(modifier = Modifier.height(ZelnixSpacing.S))
                        ZelnixButton(
                            text = "Delete all chats",
                            onClick = { deletingAll = true },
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
private fun ChatRow(
    chat: ChatSession,
    time: String,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    ZelnixCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpen,
        contentPadding = PaddingValues(
            start = ZelnixSpacing.L,
            top = ZelnixSpacing.S,
            end = ZelnixSpacing.S,
            bottom = ZelnixSpacing.S
        )
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = chat.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = ZelnixColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = time,
                    style = MaterialTheme.typography.labelMedium,
                    color = ZelnixColors.TextSecondary
                )
            }
            IconButton(onClick = onRename) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Rename chat ${chat.title}",
                    tint = ZelnixColors.TextSecondary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete chat ${chat.title}",
                    tint = ZelnixColors.TextSecondary
                )
            }
        }
    }
}
