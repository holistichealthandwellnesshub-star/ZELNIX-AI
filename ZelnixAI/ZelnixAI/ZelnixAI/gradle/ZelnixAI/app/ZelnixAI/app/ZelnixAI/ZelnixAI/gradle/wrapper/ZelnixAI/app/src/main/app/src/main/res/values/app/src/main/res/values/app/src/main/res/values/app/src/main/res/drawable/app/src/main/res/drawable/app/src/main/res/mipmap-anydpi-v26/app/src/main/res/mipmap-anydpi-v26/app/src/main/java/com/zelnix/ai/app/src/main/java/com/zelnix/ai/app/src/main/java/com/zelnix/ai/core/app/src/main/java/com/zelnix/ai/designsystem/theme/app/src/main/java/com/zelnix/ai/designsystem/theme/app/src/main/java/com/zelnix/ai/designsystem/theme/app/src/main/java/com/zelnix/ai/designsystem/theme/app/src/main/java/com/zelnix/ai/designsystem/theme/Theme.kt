package com.zelnix.ai.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ZelnixDarkColorScheme = darkColorScheme(
    primary = ZelnixColors.Cyan,
    onPrimary = ZelnixColors.TextOnAccent,
    primaryContainer = ZelnixColors.CyanDeep,
    onPrimaryContainer = ZelnixColors.TextPrimary,
    secondary = ZelnixColors.Mint,
    onSecondary = ZelnixColors.TextOnAccent,
    tertiary = ZelnixColors.Mint,
    onTertiary = ZelnixColors.TextOnAccent,
    background = ZelnixColors.Background,
    onBackground = ZelnixColors.TextPrimary,
    surface = ZelnixColors.Surface,
    onSurface = ZelnixColors.TextPrimary,
    surfaceVariant = ZelnixColors.Card,
    onSurfaceVariant = ZelnixColors.TextSecondary,
    outline = ZelnixColors.Border,
    outlineVariant = ZelnixColors.Border,
    error = ZelnixColors.Error,
    onError = ZelnixColors.TextOnAccent
)

/**
 * ZELNIX AI theme.
 *
 * Phase 1 ships the dark theme only. Light and custom themes (feature #39)
 * are PLANNED and are not stubbed here, so no control can claim to switch them.
 */
@Composable
fun ZelnixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ZelnixDarkColorScheme,
        typography = ZelnixTypography,
        shapes = ZelnixShapes,
        content = content
    )
}
