package com.potplant.garage.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.potplant.garage.ui.theme.AccentPrimary
import kotlin.math.cos
import kotlin.math.sin

// A speedometer drawn by hand. `progress` runs 0f..1f (needle fully left .. fully right).
// Angles in Compose: 0° = 3 o'clock, and they increase CLOCKWISE.
// So starting at 135° (about 7:30) and sweeping 270° leaves the gap at the bottom, like a real dial.
@Composable
fun SpeedoGauge(
    progress: Float,
    modifier: Modifier = Modifier,
    accent: Color = AccentPrimary
) {
    Canvas(modifier = modifier) {
        val p = progress.coerceIn(0f, 1f)
        val stroke = 10.dp.toPx()
        val radius = size.minDimension / 2f - stroke
        val center = Offset(size.width / 2f, size.height / 2f)
        val startAngle = 135f
        val sweep = 270f
        val arcTopLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(radius * 2f, radius * 2f)

        // 1) The faint full dial (the "track")...
        drawArc(
            color = Color.White.copy(alpha = 0.08f), startAngle = startAngle, sweepAngle = sweep,
            useCenter = false, topLeft = arcTopLeft, size = arcSize,
            style = Stroke(stroke, cap = StrokeCap.Round)
        )
        // 2) ...and the lit part on top, as far as `progress` says.
        drawArc(
            color = accent, startAngle = startAngle, sweepAngle = sweep * p,
            useCenter = false, topLeft = arcTopLeft, size = arcSize,
            style = Stroke(stroke, cap = StrokeCap.Round)
        )

        // 3) Tick marks around the dial. Ticks the needle has passed light up.
        // Position on a circle: x = centre + r*cos(angle), y = centre + r*sin(angle).
        val tickCount = 28
        for (i in 0..tickCount) {
            val fraction = i / tickCount.toFloat()
            val angle = Math.toRadians((startAngle + sweep * fraction).toDouble())
            val outer = radius - stroke * 1.6f
            val inner = outer - if (i % 4 == 0) 14.dp.toPx() else 8.dp.toPx() // every 4th tick is longer
            drawLine(
                color = if (fraction <= p) accent else Color.White.copy(alpha = 0.18f),
                start = Offset(center.x + inner * cos(angle).toFloat(), center.y + inner * sin(angle).toFloat()),
                end = Offset(center.x + outer * cos(angle).toFloat(), center.y + outer * sin(angle).toFloat()),
                strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round
            )
        }

        // 4) The needle and its hub.
        val needleAngle = Math.toRadians((startAngle + sweep * p).toDouble())
        val needleLength = radius * 0.62f
        drawLine(
            color = Color.White, start = center,
            end = Offset(center.x + needleLength * cos(needleAngle).toFloat(), center.y + needleLength * sin(needleAngle).toFloat()),
            strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round
        )
        drawCircle(Color(0xFF232B35), radius = 9.dp.toPx(), center = center)
        drawCircle(accent, radius = 4.dp.toPx(), center = center)
    }
}