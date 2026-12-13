package com.zelnix.ai.ui.voice

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.core.UiMessage
import com.zelnix.ai.designsystem.components.InlineMessage
import com.zelnix.ai.designsystem.components.SectionHeader
import com.zelnix.ai.designsystem.components.ZelnixButton
import com.zelnix.ai.designsystem.components.ZelnixButtonStyle
import com.zelnix.ai.designsystem.components.ZelnixCard
import com.zelnix.ai.designsystem.components.ZelnixScreen
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.domain.model.chat.ChatRole
import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.domain.voice.VoiceError
import com.zelnix.ai.domain.voice.VoiceState
import com.zelnix.ai.ui.common.FeatureInfoLinks
import com.zelnix.ai.ui.orb.ZelnixOrb
import com.zelnix.ai.ui.orb.toOrbState

private const val MAX_TRANSCRIPT_MESSAGES = 6

/** The voice assistant: the Orb, Talk and Stop controls, and a short transcript. */
@Composable
fun VoiceScreen(
    chatId: Long?,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChat: (Long) -> Unit,
    onOpenWakeWord: () -> Unit,
    onOpenFeatureInfo: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: VoiceViewModel = viewModel(
        factory = remember(chatId) { VoiceViewModel.factory(chatId) }
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val view = LocalView.current
    var pendingContinuous by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions()
        if (granted) {
            if (pendingContinuous) viewModel.startContinuous() else viewModel.startTurn()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshPermissions() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.stopIfActive() }

    // The screen stays on only while a voice turn runs, so the microphone is not cut off.
    DisposableEffect(state.active) {
        view.keepScreenOn = state.active
        onDispose { view.keepScreenOn = false }
    }

    val talk: (Boolean) -> Unit = { continuous ->
        if (state.micGranted) {
            if (continuous) viewModel.startContinuous() else viewModel.startTurn()
        } else {
            pendingContinuous = continuous
            micLauncher.launch(AppPermission.MICROPHONE.manifestName)
        }
    }

    val notice: UiMessage? = state.notice
        ?: state.error
            ?.takeIf { state.voiceState == VoiceState.ERROR }
            ?.let { UiMessage(it.userMessage, MessageKind.ERROR) }

    ZelnixScreen(
        title = "Voice",
        modifier = modifier,
        onBack = onBack,
        actions = {
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Voice settings",
                    tint = ZelnixColors.Mint
                )
            }
        }
    ) {
        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ZelnixOrb(state = state.voiceState.toOrbState(), orbSize = 220.dp)
        }
        Spacer(modifier = Modifier.height(ZelnixSpacing.M))
        Text(
            text = state.voiceState.toOrbState().label,
            style = MaterialTheme.typography.headlineMedium,
            color = ZelnixColors.TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = VoiceNotices.statusLine(state.voiceState, state.partialText),
            style = MaterialTheme.typography.bodyMedium,
            color = ZelnixColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite }
        )

        notice?.let {
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            InlineMessage(it, onDismiss = viewModel::dismissNotice)
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        when {
            !state.recognizerAvailable -> InlineMessage(
                VoiceError.RecognizerUnavailable.userMessage,
                MessageKind.ERROR
            )

            state.wakeActive -> {
                InlineMessage(
                    text = "Wake word listening is on and is using the microphone. " +
                        "Stop it to talk here.",
                    kind = MessageKind.INFO
                )
                Spacer(modifier = Modifier.height(ZelnixSpacing.S))
                ZelnixButton(
                    text = "Open wake word settings",
                    onClick = onOpenWakeWord,
                    style = ZelnixButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            state.active -> {
                ZelnixButton(
                    text = "Stop",
                    onClick = viewModel::stop,
                    icon = Icons.Filled.Stop,
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.voiceState == VoiceState.SPEAKING) {
                    Spacer(modifier = Modifier.height(ZelnixSpacing.S))
                    ZelnixButton(
                        text = if (state.mode == VoiceMode.CONTINUOUS) "Interrupt and speak" else "Interrupt",
                        onClick = viewModel::interrupt,
                        style = ZelnixButtonStyle.Secondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            else -> {
                if (!state.micGranted) {
                    InlineMessage(
                        text = "Microphone permission is needed. Tap Talk and allow it when Android asks.",
                        kind = MessageKind.WARNING
                    )
                    Spacer(modifier = Modifier.height(ZelnixSpacing.S))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)) {
                    ZelnixButton(
                        text = "Talk",
                        onClick = { talk(false) },
                        icon = Icons.Filled.Mic,
                        modifier = Modifier.weight(1f)
                    )
                    ZelnixButton(
                        text = "Keep talking",
                        onClick = { talk(true) },
                        style = ZelnixButtonStyle.Secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "Talk is one question and one answer. Keep talking continues until " +
                        "you tap Stop or stay silent.",
                    style = MaterialTheme.typography.labelMedium,
                    color = ZelnixColors.TextSecondary,
                    modifier = Modifier.padding(top = ZelnixSpacing.S)
                )
            }
        }

        val retryId = state.retryChatId
        if (retryId != null && !state.active) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            ZelnixButton(
                text = "Open chat to try again",
                onClick = { onOpenChat(retryId) },
                style = ZelnixButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.messages.isNotEmpty()) {
            SectionHeader(title = "Conversation")
            ZelnixCard(modifier = Modifier.fillMaxWidth()) {
                state.messages.takeLast(MAX_TRANSCRIPT_MESSAGES).forEachIndexed { index, message ->
                    if (index > 0) Spacer(modifier = Modifier.height(ZelnixSpacing.M))
                    val who = if (message.role == ChatRole.USER) {
                        "You"
                    } else {
                        "ZELNIX AI" + (message.provider?.let { " · ${it.displayName}" } ?: "")
                    }
                    Text(
                        text = who,
                        style = MaterialTheme.typography.labelMedium,
                        color = ZelnixColors.TextSecondary
                    )
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZelnixColors.TextPrimary,
                        maxLines = 8,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            val id = state.chatId
            if (id != null) {
                Spacer(modifier = Modifier.height(ZelnixSpacing.S))
                ZelnixButton(
                    text = "Open full chat",
                    onClick = { onOpenChat(id) },
                    style = ZelnixButtonStyle.Secondary,
                    icon = Icons.AutoMirrored.Filled.Chat,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!state.active && !state.wakeActive) {
                    Spacer(modifier = Modifier.height(ZelnixSpacing.S))
                    ZelnixButton(
                        text = "New conversation",
                        onClick = viewModel::newChat,
                        style = ZelnixButtonStyle.Secondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        SectionHeader(title = "Privacy")
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Speech recognition uses your phone's recognizer. On many phones that sends " +
                    "your audio to Google. Your words are then sent as text to your selected AI " +
                    "provider. Spoken replies use the phone voice, or ElevenLabs if you chose it, " +
                    "which receives the reply text.",
                style = MaterialTheme.typography.bodyMedium,
                color = ZelnixColors.TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        FeatureInfoLinks(featureIds = listOf(12), onOpen = onOpenFeatureInfo)
        Spacer(modifier = Modifier.height(ZelnixSpacing.XXL))
    }
}
