package com.zelnix.ai.ui.permission

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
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
import com.zelnix.ai.core.UiMessage
import com.zelnix.ai.data.permission.AppSettingsIntents
import com.zelnix.ai.designsystem.components.InlineMessage
import com.zelnix.ai.designsystem.components.SectionHeader
import com.zelnix.ai.designsystem.components.StatusChip
import com.zelnix.ai.designsystem.components.ZelnixButton
import com.zelnix.ai.designsystem.components.ZelnixButtonStyle
import com.zelnix.ai.designsystem.components.ZelnixCard
import com.zelnix.ai.designsystem.components.ZelnixScreen
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.domain.permission.AppPermission
import com.zelnix.ai.domain.permission.PermissionFix
import com.zelnix.ai.domain.permission.fixAt
import com.zelnix.ai.ui.common.FeatureInfoLinks
import com.zelnix.ai.ui.common.openSettings

/** Shows what ZELNIX AI is allowed to use, why it asks, and how to fix a denied permission. */
@Composable
fun PermissionsScreen(
    onBack: () -> Unit,
    onOpenFeatureInfo: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PermissionsViewModel = viewModel(factory = PermissionsViewModel.Factory)
) {
    val granted by viewModel.granted.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var message by remember { mutableStateOf<UiMessage?>(null) }
    var pending by remember { mutableStateOf<AppPermission?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { allowed ->
        val permission = pending
        pending = null
        viewModel.refresh()
        message = if (allowed) {
            UiMessage("${permission?.title ?: "Permission"} allowed.", MessageKind.SUCCESS)
        } else {
            UiMessage(
                "Not allowed. If Android no longer shows the question, tap Open app settings " +
                    "and allow it there.",
                MessageKind.WARNING
            )
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    ZelnixScreen(title = "Permissions", modifier = modifier, onBack = onBack) {
        Spacer(modifier = Modifier.height(ZelnixSpacing.S))
        Text(
            text = "ZELNIX AI asks only when you use a feature that needs a permission. " +
                "Other permissions (contacts, camera, files, screen sharing) will appear here " +
                "when the features that need them are built.",
            style = MaterialTheme.typography.bodyMedium,
            color = ZelnixColors.TextSecondary
        )

        message?.let {
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
            InlineMessage(it, onDismiss = { message = null })
        }

        SectionHeader(title = "Current permissions")
        AppPermission.entries.forEach { permission ->
            val isGranted = granted[permission] == true
            ZelnixCard(modifier = Modifier.fillMaxWidth()) {
                Row {
                    Text(
                        text = permission.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = ZelnixColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (isGranted) {
                        StatusChip(label = "Allowed", color = ZelnixColors.Success)
                    } else {
                        StatusChip(label = "Not allowed", color = ZelnixColors.Warning)
                    }
                }
                Text(
                    text = permission.reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZelnixColors.TextSecondary,
                    modifier = Modifier.padding(top = ZelnixSpacing.S)
                )
                if (!isGranted) {
                    Spacer(modifier = Modifier.height(ZelnixSpacing.M))
                    ZelnixButton(
                        text = "Allow ${permission.title.lowercase()}",
                        onClick = {
                            when (permission.fixAt(Build.VERSION.SDK_INT)) {
                                PermissionFix.REQUEST_DIALOG -> {
                                    pending = permission
                                    launcher.launch(permission.manifestName)
                                }
                                PermissionFix.OPEN_NOTIFICATION_SETTINGS -> {
                                    val opened = openSettings(
                                        context,
                                        AppSettingsIntents.notificationSettings(context),
                                        AppSettingsIntents.appDetails(context)
                                    )
                                    if (!opened) {
                                        message = UiMessage(
                                            "This phone could not open the settings page.",
                                            MessageKind.ERROR
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(modifier = Modifier.height(ZelnixSpacing.M))
        }

        ZelnixButton(
            text = "Open app settings",
            onClick = {
                if (!openSettings(context, AppSettingsIntents.appDetails(context))) {
                    message = UiMessage(
                        "This phone could not open the settings page.",
                        MessageKind.ERROR
                    )
                }
            },
            style = ZelnixButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth()
        )

        SectionHeader(title = "If something does not work")
        ZelnixCard(modifier = Modifier.fillMaxWidth()) {
            listOf(
                "Denied twice? Android stops asking. Use Open app settings, then Permissions.",
                "Microphone blocked for all apps? On Android 12 and later check the " +
                    "microphone switch in the quick settings or under Privacy.",
                "Another app using the microphone, such as a call or a recorder, can block voice.",
                "Notifications turned off? Wake word listening needs them so the microphone " +
                    "is never used invisibly."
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
        FeatureInfoLinks(featureIds = listOf(24), onOpen = onOpenFeatureInfo)
        Spacer(modifier = Modifier.height(ZelnixSpacing.XXL))
    }
}
