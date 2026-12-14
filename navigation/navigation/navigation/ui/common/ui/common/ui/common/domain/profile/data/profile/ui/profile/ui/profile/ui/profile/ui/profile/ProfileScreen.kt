package com.zelnix.ai.ui.profile

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.designsystem.components.ConfirmDialog
import com.zelnix.ai.designsystem.components.InlineMessage
import com.zelnix.ai.designsystem.components.SectionHeader
import com.zelnix.ai.designsystem.components.StatusChip
import com.zelnix.ai.designsystem.components.ZelnixButton
import com.zelnix.ai.designsystem.components.ZelnixCard
import com.zelnix.ai.designsystem.components.ZelnixScreen
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.ui.common.FeatureInfoLinks

/** Owner and Guest mode. Guest mode hides the owner's data; it is not a security lock. */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onOpenFeatureInfo: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmGuest by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.exitGuest(credentialConfirmed = true)
        } else {
            viewModel.credentialNotConfirmed()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshDeviceLock() }

    if (confirmGuest) {
        ConfirmDialog(
            title = "Start guest mode?",
            text = "Your chats, notes and preferences are hidden until you switch back, and the " +
                "guest session is deleted when it ends. Guests cannot open AI Model, Voice or " +
                "Wake word settings, but their messages use your AI account. This is not a " +
                "security lock: it does not protect you if someone has your unlocked phone.",
            confirmLabel = "Start guest mode",
            onConfirm = {
                confirmGuest = false
                viewModel.enterGuest()
            },
            onDismiss = { confirmGuest = false }
        )
    }

    ZelnixScreen(title = "Owner & Guest", modifier = modifier, onBack = onBack) {
        Spacer(modifier = Modifier.height(ZelnixSpacing.S))
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            val profile = state.profile
            if (profile == ProfileId.GUEST) {
                StatusChip(label = "Guest mode", color = ZelnixColors.Warning)
            } else {
                StatusChip(label = "Owner mode", color = ZelnixColors.Success)
            }
            Text(
                text = if (profile == ProfileId.GUEST) {
                    "You are using a clean guest session. Your Owner chats, notes and preferences " +
                        "are hidden, not deleted."
                } else {
                    "You are using your own chats, notes and preferences."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = ZelnixColors.TextSecondary,
                modifier = Modifier.padding(top = ZelnixSpacing.M)
            )
        }

        state.message?.let {
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            InlineMessage(it, onDismiss = viewModel::dismissMessage)
        }

        if (!state.deviceSecure) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            InlineMessage(
                text = "This phone has no screen lock. Without one, anyone using the phone can " +
                    "switch from guest mode back to Owner mode. Set a PIN, pattern or password " +
                    "in Android settings first.",
                kind = MessageKind.WARNING
            )
        }

        Spacer(modifier = Modifier.height(ZelnixSpacing.L))
        if (state.profile == ProfileId.GUEST) {
            ZelnixButton(
                text = "Switch back to Owner",
                onClick = {
                    viewModel.refreshDeviceLock()
                    val intent = ConfirmCredential.intent(
                        context,
                        "Switch back to Owner",
                        "Confirm your screen lock to see your chats and notes again."
                    )
                    if (intent != null) {
                        launcher.launch(intent)
                    } else {
                        viewModel.exitGuest(credentialConfirmed = false)
                    }
                },
                enabled = !state.working,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Android will ask for your screen lock. When you switch back, the guest " +
                    "session is deleted.",
                style = MaterialTheme.typography.labelMedium,
                color = ZelnixColors.TextSecondary,
                modifier = Modifier.padding(top = ZelnixSpacing.S)
            )
        } else {
            ZelnixButton(
                text = "Start guest mode",
                onClick = { confirmGuest = true },
                enabled = !state.working && state.profile != null,
                modifier = Modifier.fillMaxWidth()
            )
        }

        SectionHeader(title = "What guest mode does")
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            listOf(
                "The guest starts with no chats, notes or preferences. Yours are hidden, not deleted.",
                "Everything a guest creates is deleted when guest mode ends, and also the next " +
                    "time the app starts as Owner.",
                "Guests cannot open AI Model, Voice settings or Wake word, which hold your API keys " +
                    "or use the microphone in the background. Wake word listening stops when you switch.",
                "Guest messages are sent to your AI provider and count against your quota. Voice " +
                    "replies may use your ElevenLabs account too.",
                "Guest mode is not a security feature. Chats are stored on the phone without " +
                    "encryption, and someone with your unlocked phone can still reach them through " +
                    "Android."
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
        FeatureInfoLinks(featureIds = listOf(17), onOpen = onOpenFeatureInfo)
        Spacer(modifier = Modifier.height(ZelnixSpacing.XXL))
    }
}
