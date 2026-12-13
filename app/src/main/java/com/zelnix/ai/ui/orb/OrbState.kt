package com.zelnix.ai.ui.orb

import androidx.compose.ui.graphics.Color
import com.zelnix.ai.designsystem.theme.ZelnixColors

/**
 * Visual states of the ZELNIX AI Orb.
 *
 * @property speed Animation speed in radians per second.
 * @property pulseAmplitude How strongly the core breathes (fraction of its radius).
 */
enum class OrbState(
    val label: String,
    val description: String,
    val color: Color,
    val speed: Float,
    val pulseAmplitude: Float,
    val showRipples: Boolean,
    val showSpinner: Boolean
) {
    IDLE("Idle", "Calm and waiting.", ZelnixColors.Cyan, 1.2f, 0.04f, false, false),
    LISTENING("Listening", "Mint ripples move outward.", ZelnixColors.Mint, 3.0f, 0.08f, true, false),
    THINKING("Thinking", "Arcs orbit the core.", ZelnixColors.Cyan, 4.5f, 0.06f, false, true),
    SPEAKING("Speaking", "Fast pulse with ripples.", ZelnixColors.Cyan, 5.0f, 0.12f, true, false),
    INTERRUPTED("Interrupted", "Amber, motion drops.", ZelnixColors.Warning, 2.0f, 0.03f, false, false),
    ERROR("Error", "Red, minimal motion.", ZelnixColors.Error, 1.5f, 0.02f, false, false)
}
