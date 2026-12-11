package com.zelnix.ai.ui.orb

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zelnix.ai.core.FeatureStatus
import com.zelnix.ai.designsystem.components.FeatureStatusChip
import com.zelnix.ai.designsystem.components.SectionHeader
import com.zelnix.ai.designsystem.components.ZelnixCard
import com.zelnix.ai.designsystem.components.ZelnixScreen
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.domain.voice.VoiceState

/** Foreground voice assistant: speech input -> existing ChatEngine -> Android TTS. */
@Composable
fun AssistantScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    voiceViewModel: AssistantVoiceViewModel = viewModel(
        factory = AssistantVoiceViewModel.factory()
    )
) {
    val state by voiceViewModel.uiState.collectAsState()
    val microphonePermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        voiceViewModel.onMicrophonePermissionResult(granted)
    }

    val orbState = when (state.voiceState) {
        VoiceState.IDLE -> OrbState.IDLE
        VoiceState.LISTENING -> OrbState.LISTENING
        VoiceState.THINKING -> OrbState.THINKING
        VoiceState.SPEAKING -> OrbState.SPEAKING
        VoiceState.INTERRUPTED -> OrbState.INTERRUPTED
        VoiceState.ERROR -> OrbState.ERROR
    }

    ZelnixScreen(
        title = "ZELNIX AI Assistant",
        modifier = modifier,
        onBack = onBack
    ) {
        Spacer(modifier = Modifier.height(ZelnixSpacing.XL))
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            ZelnixOrb(state = orbState)
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        Text(
            text = orbState.label,
            style = MaterialTheme.typography.headlineMedium,
            color = ZelnixColors.TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = when (state.voiceState) {
                VoiceState.IDLE -> "Tap the microphone and speak."
                VoiceState.LISTENING -> state.partialTranscript.ifBlank { "Listening…" }
                VoiceState.THINKING -> "ZELNIX is preparing your reply…"
                VoiceState.SPEAKING -> "ZELNIX is speaking. Tap Stop to interrupt."
                VoiceState.INTERRUPTED -> "Voice interaction stopped."
                VoiceState.ERROR -> "Voice interaction needs attention."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = ZelnixColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        Button(
            onClick = {
                if (state.isWorking) {
                    voiceViewModel.stopVoice()
                } else {
                    microphonePermission.launch("android.permission.RECORD_AUDIO")
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (state.isWorking) "Stop" else "MIC · START TALKING")
        }
        if (state.voiceState == VoiceState.ERROR ||
            state.voiceState == VoiceState.INTERRUPTED
        ) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            OutlinedButton(
                onClick = {
                    microphonePermission.launch("android.permission.RECORD_AUDIO")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Try again")
            }
        }

        state.transcript.takeIf { it.isNotBlank() }?.let { transcript ->
            Spacer(modifier = Modifier.height(ZelnixSpacing.L))
            SectionHeader(title = "You said")
            ZelnixCard(modifier = Modifier.fillMaxWidth()) {
                Text(transcript, style = MaterialTheme.typography.bodyMedium)
            }
        }

        state.reply.takeIf { it.isNotBlank() }?.let { reply ->
            Spacer(modifier = Modifier.height(ZelnixSpacing.L))
            SectionHeader(title = "ZELNIX replied")
            ZelnixCard(modifier = Modifier.fillMaxWidth()) {
                Text(reply, style = MaterialTheme.typography.bodyMedium)
            }
        }

        state.errorMessage?.let { message ->
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            ZelnixCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZelnixColors.Error
                )
            }
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            FeatureStatusChip(status = FeatureStatus.PARTIAL)
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            Text(
                text = "Voice conversation is active only while this screen is in use. " +
                    "Android speech recognition may process audio through Google or your " +
                    "phone manufacturer's service; offline recognition is not guaranteed. " +
                    "Always-on wake word and background listening are not included in this batch.",
                style = MaterialTheme.typography.bodySmall,
                color = ZelnixColors.TextSecondary
            )
        }
        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        VoiceSettingsPanel(
            settings = state.voiceSettings,
            message = state.settingsMessage,
            onSave = voiceViewModel::saveVoiceSettings
        )

        Spacer(modifier = Modifier.height(ZelnixSpacing.XXL))
    }
}
