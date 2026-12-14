package com.zelnix.ai.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.zelnix.ai.designsystem.theme.ZelnixColors

/** Shown while the app finds out which profile is active. No data is read before that. */
@Composable
fun LoadingScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ZelnixColors.Background),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = ZelnixColors.Cyan)
    }
}
