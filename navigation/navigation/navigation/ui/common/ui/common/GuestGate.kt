package com.zelnix.ai.ui.common

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.zelnix.ai.designsystem.components.ZelnixButton
import com.zelnix.ai.designsystem.components.ZelnixButtonStyle
import com.zelnix.ai.designsystem.components.ZelnixScreen
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.domain.model.profile.ProfileId
import com.zelnix.ai.navigation.AccessPolicy

/** Shows [content] if the profile may open [route], otherwise an "Owner only" screen. The content is then never composed. */
@Composable
fun GuestGate(
    route: String,
    profile: ProfileId,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    content: @Composable () -> Unit
) {
    if (AccessPolicy.isAllowed(route, profile)) {
        content()
    } else {
        ZelnixScreen(title = "Owner only", onBack = onBack) {
            Spacer(modifier = Modifier.height(ZelnixSpacing.L))
            Text(
                text = AccessPolicy.restrictedReason(route),
                style = MaterialTheme.typography.bodyLarge,
                color = ZelnixColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(ZelnixSpacing.L))
            ZelnixButton(
                text = "Owner & Guest",
                onClick = onOpenProfile,
                style = ZelnixButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
