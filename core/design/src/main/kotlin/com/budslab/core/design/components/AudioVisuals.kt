package com.budslab.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.budslab.core.design.theme.BudsColors
import kotlin.math.ln

/**
 * Logarithmic frequency-response curve canvas (20 Hz - 20 kHz, -15 dB to +15 dB).
 */
@Composable
fun FrequencyResponseGraph(
    responsePointsDb: List<Pair<Float, Float>>,
    modifier: Modifier = Modifier,
    minDb: Float = -15f,
    maxDb: Float = 15f
) {
    val shape = RoundedCornerShape(12.dp)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(shape)
            .background(BudsColors.Background)
            .border(1.dp, BudsColors.Divider, shape)
    ) {
        val w = size.width
        val h = size.height
        val zeroY = h * (maxDb / (maxDb - minDb))

        // Horizontal dB grid lines
        val dbLines = listOf(-12f, -6f, 0f, 6f, 12f)
        for (db in dbLines) {
            val y = h * ((maxDb - db) / (maxDb - minDb))
            drawLine(
                color = if (db == 0f) BudsColors.SecondaryText.copy(alpha = 0.5f) else BudsColors.Divider,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = if (db == 0f) 1.5f else 1f
            )
        }

        // Vertical log-frequency grid lines
        val minLog = ln(20.0).toFloat()
        val maxLog = ln(20000.0).toFloat()
        val freqMarkers = listOf(50f, 100f, 250f, 500f, 1000f, 2000f, 5000f, 10000f)
        for (f in freqMarkers) {
            val x = w * ((ln(f.toDouble()).toFloat() - minLog) / (maxLog - minLog))
            drawLine(
                color = BudsColors.Divider,
                start = Offset(x, 0f),
                end = Offset(x, h),
                strokeWidth = 1f
            )
        }

        if (responsePointsDb.size < 2) return@Canvas

        val curvePath = Path()
        val fillPath = Path()
        responsePointsDb.forEachIndexed { idx, (freq, db) ->
            val clampedFreq = freq.coerceIn(20f, 20000f)
            val x = w * ((ln(clampedFreq.toDouble()).toFloat() - minLog) / (maxLog - minLog))
            val clampedDb = db.coerceIn(minDb, maxDb)
            val y = h * ((maxDb - clampedDb) / (maxDb - minDb))
            if (idx == 0) {
                curvePath.moveTo(x, y)
                fillPath.moveTo(x, zeroY)
                fillPath.lineTo(x, y)
            } else {
                curvePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == responsePointsDb.lastIndex) {
                fillPath.lineTo(x, zeroY)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(BudsColors.AccentRed.copy(alpha = 0.35f), Color.Transparent)
            )
        )
        drawPath(
            path = curvePath,
            color = BudsColors.AccentRed,
            style = Stroke(width = 3f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Real-time FFT spectrum bar visualiser in Nothing OS style.
 */
@Composable
fun SpectrumVisualizerCanvas(
    magnitudes: FloatArray,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(shape)
            .background(BudsColors.Background)
            .border(1.dp, BudsColors.Divider, shape)
    ) {
        if (magnitudes.isEmpty()) return@Canvas
        val w = size.width
        val h = size.height
        val count = magnitudes.size
        val step = w / count
        val barWidth = (step * 0.65f).coerceAtLeast(2f)

        for (i in 0 until count) {
            val mag = magnitudes[i].coerceIn(0f, 1f)
            val barH = mag * (h - 12f)
            val x = i * step + (step - barWidth) / 2f
            val color = if (mag > 0.78f) BudsColors.AccentRed else BudsColors.PrimaryText.copy(alpha = 0.85f)
            drawLine(
                color = color,
                start = Offset(x + barWidth / 2f, h - 6f),
                end = Offset(x + barWidth / 2f, h - 6f - barH),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Stereo L/R peak & RMS meter bar.
 */
@Composable
fun StereoLevelMeter(
    leftDb: Float,
    rightDb: Float,
    clipping: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(shape)
            .background(BudsColors.Background)
            .border(1.dp, if (clipping) BudsColors.AccentRed else BudsColors.Divider, shape)
    ) {
        val w = size.width - 16f
        val leftNorm = ((leftDb + 60f) / 60f).coerceIn(0f, 1f)
        val rightNorm = ((rightDb + 60f) / 60f).coerceIn(0f, 1f)

        drawLine(
            color = if (leftNorm > 0.92f) BudsColors.AccentRed else BudsColors.PrimaryText,
            start = Offset(8f, 11f),
            end = Offset(8f + w * leftNorm, 11f),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = if (rightNorm > 0.92f) BudsColors.AccentRed else BudsColors.PrimaryText,
            start = Offset(8f, 23f),
            end = Offset(8f + w * rightNorm, 23f),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
    }
}
