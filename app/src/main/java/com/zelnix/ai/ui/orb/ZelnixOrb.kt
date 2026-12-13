package com.zelnix.ai.ui.orb

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sin

private const val TWO_PI = 6.2831855f

private fun Color.withAlpha(alpha: Float): Color = copy(alpha = alpha.coerceIn(0f, 1f))

/**
 * Glowing ZELNIX AI Orb. No human or robot avatar: only light and motion.
 *
 * All transitions between states are animated. [glowIntensity] scales the glow
 * (custom glow settings arrive in a later phase; Phase 1 uses the default).
 */
@Composable
fun ZelnixOrb(
    state: OrbState,
    modifier: Modifier = Modifier,
    orbSize: Dp = 240.dp,
    glowIntensity: Float = 1f
) {
    val color by animateColorAsState(
        targetValue = state.color,
        animationSpec = tween(600),
        label = "orbColor"
    )
    val speed by animateFloatAsState(
        targetValue = state.speed,
        animationSpec = tween(600),
        label = "orbSpeed"
    )
    val amplitude by animateFloatAsState(
        targetValue = state.pulseAmplitude,
        animationSpec = tween(600),
        label = "orbAmplitude"
    )
    val ripples by animateFloatAsState(
        targetValue = if (state.showRipples) 1f else 0f,
        animationSpec = tween(600),
        label = "orbRipples"
    )
    val spinner by animateFloatAsState(
        targetValue = if (state.showSpinner) 1f else 0f,
        animationSpec = tween(600),
        label = "orbSpinner"
    )

    // A single continuous phase whose speed changes smoothly, so switching
    // state never makes the animation jump.
    val currentSpeed = rememberUpdatedState(speed)
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = (now - last) / 1_000_000_000f
            last = now
            phase = (phase + dt * currentSpeed.value) % TWO_PI
        }
    }

    Canvas(
        modifier = modifier
            .size(orbSize)
            .semantics { contentDescription = "ZELNIX AI orb, ${state.label}" }
    ) {
        val c = center
        val base = size.minDimension / 2f
        val glow = glowIntensity.coerceIn(0f, 1.5f)
        val coreRadius = base * 0.46f * (1f + amplitude * sin(phase))

        // Outer glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color.withAlpha(0.35f * glow),
                    color.withAlpha(0.10f * glow),
                    Color.Transparent
                ),
                center = c,
                radius = base
            ),
            radius = base,
            center = c
        )

        // Inner halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.withAlpha(0.45f * glow), Color.Transparent),
                center = c,
                radius = coreRadius * 1.7f
            ),
            radius = coreRadius * 1.7f,
            center = c
        )

        // Ripples (listening and speaking)
        if (ripples > 0.01f) {
            for (i in 0 until 3) {
                val t = ((phase / TWO_PI) + i / 3f) % 1f
                drawCircle(
                    color = color.withAlpha((1f - t) * 0.5f * ripples * glow),
                    radius = coreRadius * (1f + 0.7f * t),
                    center = c,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Orbiting arcs (thinking)
        if (spinner > 0.01f) {
            val ringRadius = coreRadius * 1.35f
            val startAngle = phase / TWO_PI * 360f
            for (k in 0 until 3) {
                drawArc(
                    color = color.withAlpha(0.9f * spinner),
                    startAngle = startAngle + k * 120f,
                    sweepAngle = 50f,
                    useCenter = false,
                    topLeft = Offset(c.x - ringRadius, c.y - ringRadius),
                    size = Size(ringRadius * 2f, ringRadius * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Core
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.withAlpha(0.95f),
                    color,
                    color.withAlpha(0.55f)
                ),
                center = Offset(c.x - coreRadius * 0.25f, c.y - coreRadius * 0.3f),
                radius = coreRadius * 1.3f
            ),
            radius = coreRadius,
            center = c
        )
        drawCircle(
            color = color.withAlpha(0.9f),
            radius = coreRadius,
            center = c,
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}
