package com.zelnix.ai.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zelnix.ai.designsystem.theme.ZelnixColors

/** Circular ZELNIX grid logo: a cyan ring around a 2x2 grid of dots. */
@Composable
fun ZelnixLogo(
    modifier: Modifier = Modifier,
    logoSize: Dp = 40.dp
) {
    Canvas(modifier = modifier.size(logoSize)) {
        val c = center
        val ringRadius = size.minDimension / 2f - 1.5.dp.toPx()
        drawCircle(
            color = ZelnixColors.Cyan,
            radius = ringRadius,
            center = c,
            style = Stroke(width = 2.dp.toPx())
        )
        val offset = size.minDimension * 0.14f
        val dotRadius = size.minDimension * 0.065f
        drawCircle(ZelnixColors.Mint, dotRadius, Offset(c.x - offset, c.y - offset))
        drawCircle(ZelnixColors.Cyan, dotRadius, Offset(c.x + offset, c.y - offset))
        drawCircle(ZelnixColors.Cyan, dotRadius, Offset(c.x - offset, c.y + offset))
        drawCircle(ZelnixColors.Mint, dotRadius, Offset(c.x + offset, c.y + offset))
    }
}
