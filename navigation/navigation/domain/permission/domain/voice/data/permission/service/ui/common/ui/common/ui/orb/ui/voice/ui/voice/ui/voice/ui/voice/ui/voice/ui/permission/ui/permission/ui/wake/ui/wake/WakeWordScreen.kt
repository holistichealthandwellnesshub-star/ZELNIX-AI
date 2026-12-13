package com.zelnix.ai.ui.wake

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.data.permission.AppSettingsIntents
import com.zelnix.ai.designsystem.components.InlineMessage
import com.zelnix.ai.designsystem.components.SectionHeader
import com.zelnix.ai.designsystem.components.StatusChip
import com.zelnix.ai.designsystem.components.ZelnixButton
import com.zelnix.ai.designsystem.components.ZelnixButtonStyle
import com.zelnix.ai.designsystem.components.ZelnixCard
import com.zelnix.ai.designsystem.components.ZelnixScreen
import com.zelnix.ai.designsystem.components.ZelnixTextField
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.domain.voice.WakePhrases
import com.zelnix.ai.domain.voice.WakeRunnerStatus
import com.zelnix.ai.domain.voice.WakeWordRunner
import com.zelnix.ai.domain.voice.describeDuration
import com.zelnix.ai.ui.common.FeatureInfoLinks
import com.zelnix.ai.ui.common.openSettings

/** Start and stop wake-word listening, manage phrases, and see why it may have stopped. */
@Composable
fun WakeWordScreen(
    onBack: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenFeatureInfo: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WakeWordViewModel = viewModel(factory = WakeWordViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshPermissions() }

    ZelnixScreen(
        title = "Wake word",
        modifier = modifier.imePadding(),
        onBack = onBack
    ) {
        Spacer(modifier = Modifier.height(ZelnixSpacing.S))
        Row(verticalAlignment = Alignment.CenterVertically) {
            when {
                state.starting -> StatusChip("Starting", ZelnixColors.Info)
                state.status.phase == WakeRunnerStatus.Phase.WAITING ->
                    StatusChip("Listening for wake phrase", ZelnixColors.Success)
                state.status.phase == WakeRunnerStatus.Phase.CONVERSING ->
                    StatusChip("Talking with you", ZelnixColors.Success)
                else -> StatusChip("Not listening", ZelnixColors.Neutral)
            }
        }
        state.status.message?.let {
            Text(
                text = if (state.active) it else "Last status: $it",
                style = MaterialTheme.typography.bodyMedium,
                color = ZelnixColors.TextSecondary,
                modifier = Modifier.padding(top = ZelnixSpacing.S)
            )
        }

        state.notice?.let {
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            InlineMessage(it, onDismiss = viewModel::dismissNotice)
        }

        if (state.missingPermissions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            InlineMessage(
                text = "Needs: ${state.missingPermissions.joinToString(", ") { it.title }}. " +
                    "Listening will not start without them, so the microphone is never used invisibly.",
                kind = MessageKind.WARNING
            )
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            ZelnixButton(
                text = "Open permissions",
                onClick = onOpenPermissions,
                style = ZelnixButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        if (state.active) {
            ZelnixButton(
                text = "Stop listening",
                onClick = viewModel::stop,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            ZelnixButton(
                text = "Start listening",
                onClick = viewModel::start,
                enabled = !state.starting,
                modifier = Modifier.fillMaxWidth()
            )
        }

        SectionHeader(title = "How it works")
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            listOf(
                "You start it, and a notification stays visible while the microphone listens. " +
                    "You can stop it there too.",
                "It repeatedly runs your phone's speech recognizer and looks for a wake phrase. " +
                    "That recognizer may send audio to Google. Anything that is not a wake " +
                    "phrase is discarded by this app and never stored.",
                "It is not a dedicated wake-word engine. It can miss a phrase spoken between " +
                    "listening sessions, uses more battery, and some phones beep. \"ZELNIX\" is " +
                    "an invented word that recognizers often mishear, so a custom phrase " +
                    "made of common words may work better.",
                "It stops by itself after ${describeDuration(WakeWordRunner.DEFAULT_MAX_RUN_MILLIS)} " +
                    "and does not start again after a restart. Start it while the app is open."
            ).forEach {
                Text(
                    text = "• $it",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZelnixColors.TextPrimary,
                    modifier = Modifier.padding(bottom = ZelnixSpacing.S)
                )
            }
        }

        SectionHeader(title = "Wake phrases")
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Built in (always active)",
                style = MaterialTheme.typography.labelMedium,
                color = ZelnixColors.TextSecondary
            )
            WakePhrases.DEFAULTS.forEach {
                Text(
                    text = "\"$it\"",
                    style = MaterialTheme.typography.bodyLarge,
                    color = ZelnixColors.TextPrimary
                )
            }
            if (state.customPhrases.isNotEmpty()) {
                Spacer(modifier = Modifier.height(ZelnixSpacing.M))
                Text(
                    text = "Your phrases",
                    style = MaterialTheme.typography.labelMedium,
                    color = ZelnixColors.TextSecondary
                )
                state.customPhrases.forEach { phrase ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "\"$phrase\"",
                            style = MaterialTheme.typography.bodyLarge,
                            color = ZelnixColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { viewModel.removePhrase(phrase) },
                            modifier = Modifier.semantics {
                                contentDescription = "Remove phrase $phrase"
                            }
                        ) {
                            Text("Remove", color = ZelnixColors.Cyan)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            ZelnixTextField(
                value = state.phraseInput,
                onValueChange = viewModel::setPhraseInput,
                label = "Add a wake phrase",
                supportingText = "${WakePhrases.MIN_CHARS} to ${WakePhrases.MAX_CHARS} characters, " +
                    "up to ${WakePhrases.MAX_WORDS} words. You can add ${WakePhrases.MAX_CUSTOM}.",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(ZelnixSpacing.S))
            ZelnixButton(
                text = "Add phrase",
                onClick = viewModel::addPhrase,
                enabled = state.phraseInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Changes apply the next time listening starts.",
                style = MaterialTheme.typography.labelMedium,
                color = ZelnixColors.TextSecondary,
                modifier = Modifier.padding(top = ZelnixSpacing.S)
            )
        }

        SectionHeader(title = "Battery")
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Some phones stop background apps to save battery. If listening ends on its " +
                    "own, open the battery settings and set ZELNIX AI to unrestricted. The exact " +
                    "wording depends on your phone's maker.",
                style = MaterialTheme.typography.bodyMedium,
                color = ZelnixColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            ZelnixButton(
                text = "Open battery settings",
                onClick = {
                    openSettings(
                        context,
                        AppSettingsIntents.batteryOptimization(),
                        AppSettingsIntents.appDetails(context)
                    )
                },
                style = ZelnixButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        FeatureInfoLinks(featureIds = listOf(11, 25), onOpen = onOpenFeatureInfo)
        Spacer(modifier = Modifier.height(ZelnixSpacing.XXL))
    }
}
