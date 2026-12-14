package com.zelnix.ai.ui.chat

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.designsystem.components.InlineMessage
import com.zelnix.ai.designsystem.components.ZelnixButton
import com.zelnix.ai.designsystem.components.ZelnixButtonStyle
import com.zelnix.ai.designsystem.components.ZelnixFixedScreen
import com.zelnix.ai.designsystem.components.ZelnixTextField
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.domain.model.ai.AiError
import com.zelnix.ai.domain.model.chat.ChatMessage
import com.zelnix.ai.domain.model.chat.ChatRole
import com.zelnix.ai.ui.common.formatTimestamp
import com.zelnix.ai.ui.memory.RememberDialog
import com.zelnix.ai.ui.memory.RememberViewModel
import com.zelnix.ai.ui.orb.OrbState
import com.zelnix.ai.ui.orb.ZelnixOrb

/** One conversation. A null [chatId] is a new chat that is created when the first message is sent. */
@Composable
fun ChatScreen(
    chatId: Long?,
    onBack: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenVoice: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: ChatViewModel = viewModel(
        factory = remember(chatId) { ChatViewModel.factory(chatId) }
    )
    val rememberViewModel: RememberViewModel = viewModel(factory = RememberViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val rememberState by rememberViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshProvider() }

    LaunchedEffect(rememberState.notice) {
        rememberState.notice?.let {
            Toast.makeText(context, it.text, Toast.LENGTH_LONG).show()
            rememberViewModel.consumeNotice()
        }
    }

    val showEmptyHint = state.messages.isEmpty() && state.unsavedReply == null && !state.sending
    val itemCount = (if (showEmptyHint) 1 else 0) +
        state.messages.size +
        (if (state.unsavedReply != null) 1 else 0) +
        (if (state.sending) 1 else 0) +
        1 // footer
    LaunchedEffect(itemCount) { listState.animateScrollToItem(itemCount - 1) }

    val copy: (String) -> Unit = { text ->
        clipboard.setText(AnnotatedString(text))
        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
    }
    val lastAssistantId = state.messages.lastOrNull()
        ?.takeIf { it.role == ChatRole.ASSISTANT }?.id

    RememberDialog(state = rememberState, viewModel = rememberViewModel)

    ZelnixFixedScreen(
        title = state.title,
        modifier = modifier,
        onBack = onBack,
        actions = {
            IconButton(onClick = { onOpenVoice(state.chatId) }) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "Talk with voice",
                    tint = ZelnixColors.Mint
                )
            }
        },
        bottomBar = {
            ChatInput(
                draft = state.draft,
                enabled = !state.sending,
                onDraftChange = viewModel::setDraft,
                onSend = viewModel::send
            )
        }
    ) {
        state.activeProvider?.let {
            Text(
                text = "Using $it",
                style = MaterialTheme.typography.labelMedium,
                color = ZelnixColors.TextSecondary
            )
        }
        if (state.providerReady == false) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            InlineMessage(
                text = "The selected provider has no API key, so replies will fail until you add one.",
                kind = MessageKind.WARNING
            )
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            ZelnixButton(
                text = "Open AI settings",
                onClick = onOpenAiSettings,
                style = ZelnixButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (state.loadFailed) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            InlineMessage("Could not load this chat's messages.", MessageKind.ERROR)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ZelnixSpacing.M),
            contentPadding = PaddingValues(vertical = ZelnixSpacing.M)
        ) {
            if (showEmptyHint) {
                item(key = "empty") {
                    Text(
                        text = "Ask anything. Replies come from your selected AI provider. " +
                            "In this version the assistant can only chat in text.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZelnixColors.TextSecondary
                    )
                }
            }
            items(state.messages, key = { it.id }) { message ->
                MessageBubble(
                    message = message,
                    canRegenerate = message.id == lastAssistantId,
                    regenerateEnabled = !state.sending,
                    onCopy = { copy(message.content) },
                    onRemember = { rememberViewModel.start(message.content, state.chatId) },
                    onRegenerate = viewModel::regenerate
                )
            }
            state.unsavedReply?.let { reply ->
                item(key = "unsaved") {
                    UnsavedBubble(reply = reply, onCopy = { copy(reply.text) })
                }
            }
            if (state.sending) {
                item(key = "sending") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ZelnixOrb(state = OrbState.THINKING, orbSize = 56.dp)
                        Text(
                            text = "Waiting for ${state.activeProvider ?: "the provider"}...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZelnixColors.TextSecondary,
                            modifier = Modifier.padding(start = ZelnixSpacing.S)
                        )
                    }
                }
            }
            item(key = "footer") {
                Column(verticalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)) {
                    state.notice?.let { InlineMessage(it, onDismiss = viewModel::dismissNotice) }
                    if (state.awaitingReply) {
                        val error = state.error
                        InlineMessage(
                            text = error?.userMessage ?: "This message has no reply yet.",
                            kind = if (error != null) MessageKind.ERROR else MessageKind.INFO
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)) {
                            ZelnixButton(
                                text = "Try again",
                                onClick = viewModel::regenerate,
                                icon = Icons.Filled.Refresh,
                                modifier = Modifier.weight(1f)
                            )
                            if (error is AiError.NotConfigured || error is AiError.Unauthorized) {
                                ZelnixButton(
                                    text = "AI settings",
                                    onClick = onOpenAiSettings,
                                    style = ZelnixButtonStyle.Secondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    canRegenerate: Boolean,
    regenerateEnabled: Boolean,
    onCopy: () -> Unit,
    onRemember: () -> Unit,
    onRegenerate: () -> Unit
) {
    val isUser = message.role == ChatRole.USER
    val context = LocalContext.current
    val shape = RoundedCornerShape(16.dp)
    val meta = buildString {
        append(formatTimestamp(context, message.createdAt))
        if (!isUser && message.provider != null) {
            append(" · ")
            append(message.provider.displayName)
            message.model?.let { append(" · ").append(it) }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .clip(shape)
                .background(if (isUser) ZelnixColors.Cyan.copy(alpha = 0.16f) else ZelnixColors.Card)
                .border(
                    1.dp,
                    if (isUser) ZelnixColors.Cyan.copy(alpha = 0.4f) else ZelnixColors.Border,
                    shape
                )
                .padding(ZelnixSpacing.M)
        ) {
            SelectionContainer {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ZelnixColors.TextPrimary
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = meta,
                style = MaterialTheme.typography.labelMedium,
                color = ZelnixColors.TextSecondary,
                modifier = Modifier.padding(horizontal = ZelnixSpacing.XS)
            )
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = "Copy message",
                    tint = ZelnixColors.TextSecondary
                )
            }
            IconButton(onClick = onRemember) {
                Icon(
                    imageVector = Icons.Filled.Bookmark,
                    contentDescription = "Remember this message",
                    tint = ZelnixColors.TextSecondary
                )
            }
            if (canRegenerate) {
                IconButton(onClick = onRegenerate, enabled = regenerateEnabled) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Regenerate answer",
                        tint = ZelnixColors.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun UnsavedBubble(reply: UnsavedReply, onCopy: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
        Box(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .clip(shape)
                .background(ZelnixColors.Warning.copy(alpha = 0.10f))
                .border(1.dp, ZelnixColors.Warning.copy(alpha = 0.5f), shape)
                .padding(ZelnixSpacing.M)
        ) {
            SelectionContainer {
                Text(
                    text = reply.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ZelnixColors.TextPrimary
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Not saved · ${reply.provider.displayName} · ${reply.model}",
                style = MaterialTheme.typography.labelMedium,
                color = ZelnixColors.Warning,
                modifier = Modifier.padding(horizontal = ZelnixSpacing.XS)
            )
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = "Copy unsaved reply",
                    tint = ZelnixColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun ChatInput(
    draft: String,
    enabled: Boolean,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ZelnixColors.Surface)
            .padding(horizontal = ZelnixSpacing.M, vertical = ZelnixSpacing.S),
        verticalAlignment = Alignment.Bottom
    ) {
        ZelnixTextField(
            value = draft,
            onValueChange = onDraftChange,
            label = "Message",
            enabled = enabled,
            singleLine = false,
            maxLines = 5,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.padding(ZelnixSpacing.XS))
        FilledIconButton(
            onClick = onSend,
            enabled = enabled && draft.isNotBlank(),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = ZelnixColors.Cyan,
                contentColor = ZelnixColors.TextOnAccent,
                disabledContainerColor = ZelnixColors.CardElevated,
                disabledContentColor = ZelnixColors.Neutral
            ),
            modifier = Modifier.padding(bottom = ZelnixSpacing.S)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Send message"
            )
        }
    }
}
