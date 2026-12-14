package com.zelnix.ai.ui.personalization

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zelnix.ai.designsystem.components.ConfirmDialog
import com.zelnix.ai.designsystem.components.InlineMessage
import com.zelnix.ai.designsystem.components.SectionHeader
import com.zelnix.ai.designsystem.components.ZelnixButton
import com.zelnix.ai.designsystem.components.ZelnixButtonStyle
import com.zelnix.ai.designsystem.components.ZelnixCard
import com.zelnix.ai.designsystem.components.ZelnixScreen
import com.zelnix.ai.designsystem.components.ZelnixTextField
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.domain.model.personalization.AnswerMode
import com.zelnix.ai.domain.model.personalization.FormatStyle
import com.zelnix.ai.domain.model.personalization.Personality
import com.zelnix.ai.domain.personalization.PersonalizationRules
import com.zelnix.ai.ui.common.ChoiceGrid
import com.zelnix.ai.ui.common.FeatureInfoLinks

/** Personality, answer style, format, your name and standing instructions. */
@Composable
fun PersonalizationScreen(
    onBack: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenFeatureInfo: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PersonalizationViewModel = viewModel(factory = PersonalizationViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.settings
    var confirmReset by remember { mutableStateOf(false) }

    if (confirmReset) {
        ConfirmDialog(
            title = "Reset personalization?",
            text = "Personality, answer style, format, your name, instructions and language " +
                "settings go back to the defaults. Saved notes are not affected.",
            confirmLabel = "Reset",
            onConfirm = {
                confirmReset = false
                viewModel.resetAll()
            },
            onDismiss = { confirmReset = false }
        )
    }

    ZelnixScreen(
        title = "Personalization",
        modifier = modifier.imePadding(),
        onBack = onBack
    ) {
        Spacer(modifier = Modifier.height(ZelnixSpacing.S))
        Text(
            text = "These choices change how the assistant sounds and answers. They are added to " +
                "every request as written instructions, so a model follows them well but not " +
                "perfectly, and they never let it do more than it can.",
            style = MaterialTheme.typography.bodyMedium,
            color = ZelnixColors.TextSecondary
        )

        state.message?.let {
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            InlineMessage(it, onDismiss = viewModel::dismissMessage)
        }

        SectionHeader(title = "Personality")
        ChoiceGrid(
            options = Personality.entries,
            selected = settings.personality,
            label = { it.label },
            onSelect = viewModel::setPersonality
        )
        Text(
            text = settings.personality.summary,
            style = MaterialTheme.typography.labelMedium,
            color = ZelnixColors.TextSecondary,
            modifier = Modifier.padding(top = ZelnixSpacing.S)
        )

        SectionHeader(title = "Custom character")
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            ZelnixTextField(
                value = state.characterText,
                onValueChange = viewModel::setCharacterInput,
                label = "Describe how it should sound",
                singleLine = false,
                maxLines = 4,
                supportingText = "${state.characterText.length} / ${PersonalizationRules.CHARACTER_MAX}. " +
                    "For example: a patient maths tutor. Leave empty for none.",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            ZelnixButton(
                text = "Save character",
                onClick = viewModel::saveCharacter,
                enabled = state.characterDirty,
                modifier = Modifier.fillMaxWidth()
            )
        }

        SectionHeader(title = "Answer style")
        ChoiceGrid(
            options = AnswerMode.entries,
            selected = settings.answerMode,
            label = { it.label },
            onSelect = viewModel::setAnswerMode
        )
        Text(
            text = settings.answerMode.summary,
            style = MaterialTheme.typography.labelMedium,
            color = ZelnixColors.TextSecondary,
            modifier = Modifier.padding(top = ZelnixSpacing.S)
        )

        SectionHeader(title = "Format")
        ChoiceGrid(
            options = FormatStyle.entries,
            selected = settings.formatStyle,
            label = { it.label },
            onSelect = viewModel::setFormatStyle
        )
        Text(
            text = settings.formatStyle.summary,
            style = MaterialTheme.typography.labelMedium,
            color = ZelnixColors.TextSecondary,
            modifier = Modifier.padding(top = ZelnixSpacing.S)
        )

        SectionHeader(title = "About you")
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            ZelnixTextField(
                value = state.nameText,
                onValueChange = viewModel::setNameInput,
                label = "Your name",
                supportingText = "Up to ${PersonalizationRules.NAME_MAX} characters.",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            ZelnixButton(
                text = "Save name",
                onClick = viewModel::saveName,
                enabled = state.nameDirty,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(ZelnixSpacing.L))
            ZelnixTextField(
                value = state.instructionsText,
                onValueChange = viewModel::setInstructionsInput,
                label = "Standing instructions",
                singleLine = false,
                maxLines = 6,
                supportingText = "${state.instructionsText.length} / ${PersonalizationRules.INSTRUCTIONS_MAX}. " +
                    "For example: use metric units.",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            ZelnixButton(
                text = "Save instructions",
                onClick = viewModel::saveInstructions,
                enabled = state.instructionsDirty,
                modifier = Modifier.fillMaxWidth()
            )
        }

        SectionHeader(title = "Language")
        ZelnixButton(
            text = "Language settings",
            onClick = onOpenLanguage,
            style = ZelnixButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth()
        )

        SectionHeader(title = "Privacy")
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Everything on this screen is sent to your AI provider with every message, " +
                    "including voice messages, and is stored on this phone without encryption. " +
                    "Passwords, PINs and keys are refused.",
                style = MaterialTheme.typography.bodyMedium,
                color = ZelnixColors.TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        ZelnixButton(
            text = "Reset to defaults",
            onClick = { confirmReset = true },
            enabled = !settings.isDefault || state.nameInput != null ||
                state.characterInput != null || state.instructionsInput != null,
            style = ZelnixButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        FeatureInfoLinks(featureIds = listOf(8, 16, 37), onOpen = onOpenFeatureInfo)
        Spacer(modifier = Modifier.height(ZelnixSpacing.XXL))
    }
}
