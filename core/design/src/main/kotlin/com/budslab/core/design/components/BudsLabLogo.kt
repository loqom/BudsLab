package com.budslab.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.budslab.core.design.theme.BudsColors

/**
 * Original geometric Buds Lab emblem:
 * Minimal acoustic chamber ring with balanced stereo arcs and a sharp red resonance core.
 */
@Composable
fun BudsLabLogo(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val stroke = (w * 0.085f).coerceAtLeast(2f)

        // Subtle outer geometric ring
        drawCircle(
            color = BudsColors.Divider,
            radius = w * 0.45f,
            center = Offset(cx, cy),
            style = Stroke(width = stroke * 0.65f)
        )

        // Left & Right balanced acoustic arcs
        val arcRadius = w * 0.31f
        val arcTopLeft = Offset(cx - arcRadius, cy - arcRadius)
        val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

        drawArc(
            color = BudsColors.PrimaryText,
            startAngle = 128f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = BudsColors.PrimaryText,
            startAngle = -52f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        // Red acoustic resonance core
        drawCircle(
            color = BudsColors.AccentRed,
            radius = w * 0.135f,
            center = Offset(cx, cy)
        )
    }
}
