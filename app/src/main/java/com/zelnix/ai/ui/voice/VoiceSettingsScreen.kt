package com.zelnix.ai.ui.voice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zelnix.ai.designsystem.components.ConfirmDialog
import com.zelnix.ai.designsystem.components.InlineMessage
import com.zelnix.ai.designsystem.components.SectionHeader
import com.zelnix.ai.designsystem.components.StatusChip
import com.zelnix.ai.designsystem.components.ZelnixButton
import com.zelnix.ai.designsystem.components.ZelnixButtonStyle
import com.zelnix.ai.designsystem.components.ZelnixCard
import com.zelnix.ai.designsystem.components.ZelnixChoiceChip
import com.zelnix.ai.designsystem.components.ZelnixScreen
import com.zelnix.ai.designsystem.components.ZelnixTextField
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.domain.voice.SpeechRates
import com.zelnix.ai.domain.voice.VoiceLanguage
import com.zelnix.ai.domain.voice.VoiceProviderId
import com.zelnix.ai.ui.common.FeatureInfoLinks
import kotlin.math.roundToInt

/** Language, speed, voice provider, ElevenLabs credentials and a real preview. */
@Composable
fun VoiceSettingsScreen(
    onBack: () -> Unit,
    onOpenFeatureInfo: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VoiceSettingsViewModel = viewModel(factory = VoiceSettingsViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete ElevenLabs key?",
            text = "The key is removed from this device. You can add it again later.",
            confirmLabel = "Delete",
            onConfirm = {
                confirmDelete = false
                viewModel.deleteKey()
            },
            onDismiss = { confirmDelete = false }
        )
    }

    ZelnixScreen(
        title = "Voice settings",
        modifier = modifier.imePadding(),
        onBack = onBack
    ) {
        Spacer(modifier = Modifier.height(ZelnixSpacing.S))
        Row(horizontalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)) {
            AvailabilityChip("Speech recognition", state.recognizerAvailable)
            AvailabilityChip("Phone voice", state.ttsAvailable)
        }

        SectionHeader(title = "Spoken language")
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)
        ) {
            VoiceLanguage.entries.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)) {
                    pair.forEach { language ->
                        ZelnixChoiceChip(
                            label = language.label,
                            selected = language == state.settings.language,
                            onClick = { viewModel.setLanguage(language) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        Text(
            text = "Used for listening and for the phone voice. Hindi needs Hindi voice data " +
                "installed on the phone; if it is missing you will see an error.",
            style = MaterialTheme.typography.labelMedium,
            color = ZelnixColors.TextSecondary,
            modifier = Modifier.padding(top = ZelnixSpacing.S)
        )

        SectionHeader(title = "Voice provider")
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)
        ) {
            VoiceProviderId.entries.forEach { provider ->
                ZelnixChoiceChip(
                    label = provider.displayName,
                    selected = provider == state.settings.provider,
                    onClick = { viewModel.setProvider(provider) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (state.settings.provider == VoiceProviderId.ELEVENLABS && !state.cloudReady) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            InlineMessage(
                text = "ElevenLabs needs an API key and a voice ID below. Until both are saved, " +
                    "the phone voice speaks instead.",
                kind = com.zelnix.ai.core.MessageKind.WARNING
            )
        }

        SectionHeader(title = "Phone voice speed")
        Text(
            text = "${((state.rateValue * 10).roundToInt() / 10.0)}x",
            style = MaterialTheme.typography.titleMedium,
            color = ZelnixColors.TextPrimary
        )
        Slider(
            value = state.rateValue,
            onValueChange = viewModel::onRateChange,
            onValueChangeFinished = viewModel::commitRate,
            valueRange = SpeechRates.MIN..SpeechRates.MAX,
            colors = SliderDefaults.colors(
                thumbColor = ZelnixColors.Cyan,
                activeTrackColor = ZelnixColors.Cyan,
                inactiveTrackColor = ZelnixColors.CardElevated
            ),
            modifier = Modifier.semantics { contentDescription = "Phone voice speed" }
        )
        Text(
            text = "Applies to the phone voice only, not to ElevenLabs.",
            style = MaterialTheme.typography.labelMedium,
            color = ZelnixColors.TextSecondary
        )

        SectionHeader(title = "ElevenLabs")
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            Row {
                Text(
                    text = "Your own account",
                    style = MaterialTheme.typography.titleMedium,
                    color = ZelnixColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (state.hasCloudKey) {
                    StatusChip(label = "Key saved", color = ZelnixColors.Success)
                } else {
                    StatusChip(label = "No key", color = ZelnixColors.Warning)
                }
            }
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            ZelnixTextField(
                value = state.keyInput,
                onValueChange = viewModel::setKeyInput,
                label = if (state.hasCloudKey) "Replace API key" else "API key",
                secret = true,
                enabled = !state.working,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            Row(horizontalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)) {
                ZelnixButton(
                    text = "Save key",
                    onClick = viewModel::saveKey,
                    enabled = state.keyInput.isNotBlank() && !state.working,
                    modifier = Modifier.weight(1f)
                )
                if (state.hasCloudKey) {
                    ZelnixButton(
                        text = "Delete key",
                        onClick = { confirmDelete = true },
                        style = ZelnixButtonStyle.Secondary,
                        enabled = !state.working,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(ZelnixSpacing.L))
            ZelnixTextField(
                value = state.voiceIdText,
                onValueChange = viewModel::setVoiceIdInput,
                label = "Voice ID",
                supportingText = "Copy the voice ID from your ElevenLabs account.",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            ZelnixButton(
                text = "Save voice ID",
                onClick = viewModel::saveVoiceId,
                enabled = state.voiceIdDirty,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(ZelnixSpacing.L))
            ZelnixTextField(
                value = state.modelText,
                onValueChange = viewModel::setModelInput,
                label = "Model",
                supportingText = "Suggested: ${com.zelnix.ai.domain.voice.VoiceSettings.DEFAULT_CLOUD_MODEL}. " +
                    "Providers retire model names, so change it if requests fail.",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            Row(horizontalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)) {
                ZelnixButton(
                    text = "Save model",
                    onClick = viewModel::saveModel,
                    enabled = state.modelDirty,
                    modifier = Modifier.weight(1f)
                )
                ZelnixButton(
                    text = "Use suggested",
                    onClick = viewModel::resetModel,
                    style = ZelnixButtonStyle.Secondary,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = "When ElevenLabs is selected, the text being spoken is sent to ElevenLabs " +
                    "and counts against your quota.",
                style = MaterialTheme.typography.labelMedium,
                color = ZelnixColors.TextSecondary,
                modifier = Modifier.padding(top = ZelnixSpacing.M)
            )
        }

        SectionHeader(title = "Preview")
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Speaks a sample sentence using the saved settings above. This is the only " +
                    "test of the ElevenLabs key, voice ID and model.",
                style = MaterialTheme.typography.bodyMedium,
                color = ZelnixColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            if (state.previewing) {
                ZelnixButton(
                    text = "Stop preview",
                    onClick = viewModel::stopPreview,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                ZelnixButton(
                    text = "Preview voice",
                    onClick = viewModel::preview,
                    enabled = !state.hasUnsavedEdits,
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.hasUnsavedEdits) {
                    Text(
                        text = "Save your edits first. The preview uses saved settings.",
                        style = MaterialTheme.typography.labelMedium,
                        color = ZelnixColors.TextSecondary,
                        modifier = Modifier.padding(top = ZelnixSpacing.S)
                    )
                }
            }
        }

        state.message?.let {
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            InlineMessage(it)
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        FeatureInfoLinks(featureIds = listOf(9, 10), onOpen = onOpenFeatureInfo)
        Spacer(modifier = Modifier.height(ZelnixSpacing.XXL))
    }
}

@Composable
private fun AvailabilityChip(label: String, available: Boolean?) {
    when (available) {
        null -> StatusChip(label = "$label: checking", color = ZelnixColors.Neutral)
        true -> StatusChip(label = "$label: available", color = ZelnixColors.Success)
        false -> StatusChip(label = "$label: unavailable", color = ZelnixColors.Error)
    }
}
