package com.zelnix.ai.ui.language

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zelnix.ai.designsystem.components.InlineMessage
import com.zelnix.ai.designsystem.components.SectionHeader
import com.zelnix.ai.designsystem.components.ZelnixButton
import com.zelnix.ai.designsystem.components.ZelnixButtonStyle
import com.zelnix.ai.designsystem.components.ZelnixCard
import com.zelnix.ai.designsystem.components.ZelnixScreen
import com.zelnix.ai.designsystem.components.ZelnixSwitchRow
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.domain.model.personalization.ReplyLanguage
import com.zelnix.ai.ui.common.ChoiceGrid
import com.zelnix.ai.ui.common.FeatureInfoLinks
import com.zelnix.ai.ui.personalization.PersonalizationViewModel

/** The language the assistant writes in, and Language Lock. The spoken language is a separate setting. */
@Composable
fun LanguageScreen(
    onBack: () -> Unit,
    onOpenVoiceSettings: () -> Unit,
    onOpenFeatureInfo: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PersonalizationViewModel = viewModel(factory = PersonalizationViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.settings

    ZelnixScreen(title = "Language", modifier = modifier, onBack = onBack) {
        Spacer(modifier = Modifier.height(ZelnixSpacing.S))
        Text(
            text = "Choose the language the assistant writes in. This is the written language. " +
                "The language you speak and hear is a separate setting.",
            style = MaterialTheme.typography.bodyMedium,
            color = ZelnixColors.TextSecondary
        )

        state.message?.let {
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            InlineMessage(it, onDismiss = viewModel::dismissMessage)
        }

        SectionHeader(title = "Reply language")
        ChoiceGrid(
            options = listOf<ReplyLanguage?>(null) + ReplyLanguage.entries,
            selected = settings.preferredLanguage,
            label = { it?.label ?: "No preference" },
            onSelect = viewModel::setPreferredLanguage
        )

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            ZelnixSwitchRow(
                title = "Language Lock",
                description = if (settings.preferredLanguage == null) {
                    "Choose a reply language first. The lock keeps replies in that language even " +
                        "when you write in another one."
                } else {
                    "Always reply in ${settings.preferredLanguage.label}, even when you write in " +
                        "another language. Asking for a translation still works."
                },
                checked = settings.languageLocked,
                onCheckedChange = viewModel::setLanguageLocked,
                enabled = settings.preferredLanguage != null
            )
        }

        SectionHeader(title = "How it works")
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            listOf(
                "Without the lock, ZELNIX AI guesses the language of each message from its " +
                    "script and common words (Hindi in Devanagari, Hinglish in Roman letters, " +
                    "English) and replies to match. It is a rough guess, not AI, and it says " +
                    "nothing when it is unsure.",
                "If a message is too short to tell, your chosen reply language is used.",
                "Hinglish spoken aloud sounds odd with an English phone voice. Hindi in " +
                    "Devanagari with a Hindi voice works best.",
                "The model may still make mistakes in a language it knows less well."
            ).forEach {
                Text(
                    text = "• $it",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZelnixColors.TextPrimary,
                    modifier = Modifier.padding(bottom = ZelnixSpacing.S)
                )
            }
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        ZelnixButton(
            text = "Spoken language (Voice settings)",
            onClick = onOpenVoiceSettings,
            style = ZelnixButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        FeatureInfoLinks(featureIds = listOf(14), onOpen = onOpenFeatureInfo)
        Spacer(modifier = Modifier.height(ZelnixSpacing.XXL))
    }
}
