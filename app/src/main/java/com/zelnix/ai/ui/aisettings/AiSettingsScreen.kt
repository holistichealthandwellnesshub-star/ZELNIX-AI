package com.zelnix.ai.ui.aisettings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.designsystem.components.ConfirmDialog
import com.zelnix.ai.designsystem.components.InlineMessage
import com.zelnix.ai.designsystem.components.SectionHeader
import com.zelnix.ai.designsystem.components.StatusChip
import com.zelnix.ai.designsystem.components.ZelnixButton
import com.zelnix.ai.designsystem.components.ZelnixButtonStyle
import com.zelnix.ai.designsystem.components.ZelnixCard
import com.zelnix.ai.designsystem.components.ZelnixChoiceChip
import com.zelnix.ai.designsystem.components.ZelnixScreen
import com.zelnix.ai.designsystem.components.ZelnixSwitchRow
import com.zelnix.ai.designsystem.components.ZelnixTextField
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing

private const val MAX_LISTED_MODELS = 40

/** Provider, API key, model and fallback settings. Every control here performs a real action. */
@Composable
fun AiSettingsScreen(
    onBack: () -> Unit,
    onOpenFeatureInfo: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AiSettingsViewModel = viewModel(factory = AiSettingsViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedHasKey = state.providers.firstOrNull { it.provider == state.selected }?.hasKey

    ZelnixScreen(
        title = "AI Model",
        modifier = modifier.imePadding(),
        onBack = onBack
    ) {
        Spacer(modifier = Modifier.height(ZelnixSpacing.S))
        Text(
            text = "Add your own API key for a provider, then test it. Keys are stored encrypted " +
                "with the Android Keystore and sent only to the provider they belong to.",
            style = MaterialTheme.typography.bodyMedium,
            color = ZelnixColors.TextSecondary
        )

        state.generalMessage?.let {
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            InlineMessage(it)
        }

        SectionHeader(title = "Provider in use")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)
        ) {
            state.providers.forEach { ui ->
                ZelnixChoiceChip(
                    label = ui.provider.displayName,
                    selected = ui.provider == state.selected,
                    onClick = { viewModel.selectProvider(ui.provider) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (selectedHasKey == false) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            InlineMessage(
                text = "${state.selected.displayName} is selected but has no API key yet. " +
                    "Chat will not work until you add one below.",
                kind = MessageKind.WARNING
            )
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.M))
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            ZelnixSwitchRow(
                title = "Try the other provider if this one fails",
                description = "Off by default. Used only after a timeout, rate limit or server " +
                    "error, and only if the other provider also has a key. Your message is then " +
                    "sent to the other provider as well, and the reply is clearly labelled.",
                checked = state.fallbackEnabled,
                onCheckedChange = viewModel::setFallbackEnabled
            )
        }

        SectionHeader(title = "Providers")
        state.providers.forEach { ui ->
            ProviderCard(ui = ui, viewModel = viewModel)
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.S))
        ZelnixButton(
            text = "Status and scope",
            onClick = onOpenFeatureInfo,
            style = ZelnixButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(ZelnixSpacing.XXL))
    }
}

@Composable
private fun ProviderCard(ui: ProviderUiState, viewModel: AiSettingsViewModel) {
    val provider = ui.provider
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete ${provider.displayName} key?",
            text = "The key is removed from this device. You can add it again later.",
            confirmLabel = "Delete",
            onConfirm = {
                confirmDelete = false
                viewModel.deleteKey(provider)
            },
            onDismiss = { confirmDelete = false }
        )
    }

    ZelnixCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = provider.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = ZelnixColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (ui.hasKey) {
                StatusChip(label = "Key saved", color = ZelnixColors.Success)
            } else {
                StatusChip(label = "No key", color = ZelnixColors.Warning)
            }
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.M))
        ZelnixTextField(
            value = ui.keyInput,
            onValueChange = { viewModel.setKeyInput(provider, it) },
            label = if (ui.hasKey) "Replace API key" else "API key",
            secret = true,
            enabled = !ui.working,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(ZelnixSpacing.S))
        Row(horizontalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)) {
            ZelnixButton(
                text = "Save key",
                onClick = { viewModel.saveKey(provider) },
                enabled = ui.keyInput.isNotBlank() && !ui.working,
                modifier = Modifier.weight(1f)
            )
            if (ui.hasKey) {
                ZelnixButton(
                    text = "Delete key",
                    onClick = { confirmDelete = true },
                    style = ZelnixButtonStyle.Secondary,
                    enabled = !ui.working,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        ZelnixTextField(
            value = ui.modelText,
            onValueChange = { viewModel.setModelInput(provider, it) },
            label = "Model name",
            enabled = !ui.working,
            supportingText = "Suggested: ${provider.suggestedModel}. Providers retire models " +
                "over time, so use Check key to see what your key can use.",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(ZelnixSpacing.S))
        Row(horizontalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)) {
            ZelnixButton(
                text = "Save model",
                onClick = { viewModel.saveModel(provider) },
                enabled = ui.modelDirty && !ui.working,
                modifier = Modifier.weight(1f)
            )
            ZelnixButton(
                text = "Use suggested",
                onClick = { viewModel.resetModel(provider) },
                style = ZelnixButtonStyle.Secondary,
                enabled = !ui.working,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        Row(horizontalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)) {
            ZelnixButton(
                text = "Check key",
                onClick = { viewModel.checkKey(provider) },
                style = ZelnixButtonStyle.Secondary,
                enabled = ui.hasKey && !ui.working,
                modifier = Modifier.weight(1f)
            )
            ZelnixButton(
                text = "Test model",
                onClick = { viewModel.testModel(provider) },
                style = ZelnixButtonStyle.Secondary,
                enabled = ui.hasKey && !ui.working && !ui.modelDirty,
                modifier = Modifier.weight(1f)
            )
        }
        Text(
            text = "Test model sends one tiny real request with the saved model name and uses " +
                "a few tokens of your quota.",
            style = MaterialTheme.typography.labelMedium,
            color = ZelnixColors.TextSecondary,
            modifier = Modifier.padding(top = ZelnixSpacing.S)
        )

        if (ui.working) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            CircularProgressIndicator(
                color = ZelnixColors.Cyan,
                strokeWidth = 2.dp,
                modifier = Modifier.size(24.dp)
            )
        }

        ui.message?.let {
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            InlineMessage(it)
        }

        if (ui.models.isNotEmpty()) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            Text(
                text = "Models your key can use. Tap one to fill the field above, then Save model.",
                style = MaterialTheme.typography.labelMedium,
                color = ZelnixColors.TextSecondary
            )
            ui.models.take(MAX_LISTED_MODELS).forEach { name ->
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (name == ui.modelText) ZelnixColors.Cyan else ZelnixColors.TextPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clickable(role = Role.Button) { viewModel.setModelInput(provider, name) }
                        .padding(vertical = 12.dp)
                )
            }
            if (ui.models.size > MAX_LISTED_MODELS) {
                Text(
                    text = "${ui.models.size - MAX_LISTED_MODELS} more not shown. Type a name " +
                        "above to use one that is not listed.",
                    style = MaterialTheme.typography.labelMedium,
                    color = ZelnixColors.TextSecondary
                )
            }
        }
    }
}
