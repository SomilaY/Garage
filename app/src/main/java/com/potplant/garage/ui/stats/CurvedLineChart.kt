package com.potplant.garage.ui.stats

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.potplant.garage.ui.theme.Background
import com.potplant.garage.ui.theme.TextSecondary
import kotlin.math.ceil
import kotlin.math.roundToInt

// One dot on the chart.
data class ChartPoint(
    val shortLabel: String,  // "Nov"      (under the chart)
    val fullLabel: String,   // "Nov 2026" (inside the tooltip)
    val value: Float
)

// Turns data values into pixel positions on the canvas.
// Each point gets an equal-width "slot" and sits in the CENTRE of it. This lets the labels
// underneath line up perfectly (one equal-width label per slot).
private fun computePositions(
    points: List<ChartPoint>,
    size: IntSize,
    topInset: Float,     // empty space at the top, reserved for the floating tooltip
    bottomInset: Float
): List<Offset> {
    if (points.isEmpty() || size.width == 0) return emptyList()

    val minV = points.minOf { it.value }
    val maxV = points.maxOf { it.value }
    // If every value is identical, invent a small range so we don't divide by zero.
    val range = (maxV - minV).takeIf { it > 0f } ?: (maxV * 0.2f).coerceAtLeast(1f)
    // Pad the range so the line never touches the very top or bottom edge.
    val low = minV - range * 0.15f
    val high = maxV + range * 0.15f

    val plotHeight = size.height - topInset - bottomInset
    val slotWidth = size.width / points.size.toFloat()

    return points.mapIndexed { i, p ->
        val x = slotWidth * (i + 0.5f)
        // (value - low)/(high - low) is 0..1 from bottom to top; flip it because screen Y grows DOWNWARD.
        val y = topInset + (1f - (p.value - low) / (high - low)) * plotHeight
        Offset(x, y)
    }
}

@Composable
fun CurvedLineChart(
    points: List<ChartPoint>,
    accent: Color,
    formatValue: (Float) -> String,   // how to print a value in the tooltip, e.g. "R1 620"
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current

    // ---------- DRAW-IN ANIMATION ----------
    // `reveal` goes 0 -> 1. Later we only paint the left `reveal` fraction of the chart,
    // like a curtain being pulled aside. Restarts whenever the data changes (e.g. metric switch).
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(points) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
    }

    // ---------- TOUCH STATE ----------
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    // If the data shrinks while something is selected, ignore the stale index.
    val shownIndex = selectedIndex?.takeIf { it in points.indices }

    var chartSize by remember { mutableStateOf(IntSize.Zero) }   // filled in once the chart is measured
    var bubbleSize by remember { mutableStateOf(IntSize.Zero) }  // the tooltip's own size, for centring it

    // A light "tick" whenever the finger moves to a different month.
    LaunchedEffect(shownIndex) {
        if (shownIndex != null) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val topInset = with(density) { 56.dp.toPx() }
    val bottomInset = with(density) { 12.dp.toPx() }
    val positions = remember(points, chartSize) { computePositions(points, chartSize, topInset, bottomInset) }

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .onSizeChanged { chartSize = it }
                // ---------- THE SCRUB GESTURE ----------
                // "When a finger touches down, pick the nearest month. While it moves, keep
                //  picking. When it lifts, clear the selection."
                // We CONSUME the movement, so the page doesn't scroll while you scrub the chart.
                .pointerInput(points) {
                    awaitEachGesture {
                        fun select(x: Float) {
                            if (points.isEmpty()) return
                            val slotWidth = size.width / points.size.toFloat()
                            selectedIndex = (x / slotWidth).toInt().coerceIn(0, points.size - 1)
                        }

                        val down = awaitFirstDown()
                        select(down.position.x)
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach { change ->
                                if (change.positionChanged()) {
                                    select(change.position.x)
                                    change.consume()
                                }
                            }
                        } while (event.changes.any { it.pressed }) // keep going while a finger is down
                        selectedIndex = null
                    }
                }
        ) {
            // ---------- THE DRAWING ----------
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (positions.isEmpty()) return@Canvas
                val bottom = size.height - bottomInset

                // Faint horizontal guide lines.
                repeat(4) { i ->
                    val y = topInset + (bottom - topInset) * (i / 3f)
                    drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                }

                // THE SMOOTH CURVE.
                // For each pair of neighbouring points, `cubicTo` bends a line using two
                // "control points". We put both at the halfway-X, one level with each end,
                // so the curve leaves a point flat and arrives at the next one flat: the
                // "road easing onto each point" shape.
                val line = Path().apply {
                    moveTo(positions[0].x, positions[0].y)
                    for (i in 1 until positions.size) {
                        val prev = positions[i - 1]
                        val cur = positions[i]
                        val midX = (prev.x + cur.x) / 2f
                        cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                    }
                }

                // The soft gradient area under the curve: same path, then close it down to the floor.
                val fill = Path().apply {
                    addPath(line)
                    lineTo(positions.last().x, bottom)
                    lineTo(positions.first().x, bottom)
                    close()
                }

                // THE CURTAIN: everything inside is only painted for the left `reveal` fraction.
                // (Reading reveal.value here repaints just the canvas each frame, with no re-layout.)
                clipRect(left = 0f, top = 0f, right = size.width * reveal.value, bottom = size.height) {
                    drawPath(
                        path = fill,
                        brush = Brush.verticalGradient(
                            colors = listOf(accent.copy(alpha = 0.35f), Color.Transparent),
                            startY = topInset,
                            endY = bottom
                        )
                    )
                    drawPath(
                        path = line,
                        color = accent,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // Small dot on every point (only when there are few enough not to look cluttered).
                    if (positions.size <= 12) {
                        positions.forEach { drawCircle(accent, radius = 3.5.dp.toPx(), center = it) }
                    }
                }

                // THE SCRUB MARKER: a vertical line plus a glowing dot on the selected point.
                shownIndex?.let { i ->
                    val p = positions[i]
                    drawLine(Color.White.copy(alpha = 0.25f), p, Offset(p.x, bottom), 1.dp.toPx())
                    drawCircle(accent.copy(alpha = 0.30f), radius = 11.dp.toPx(), center = p) // halo
                    drawCircle(accent, radius = 6.dp.toPx(), center = p)
                    drawCircle(Background, radius = 2.5.dp.toPx(), center = p)                 // hollow centre
                }
            }

            // ---------- THE FLOATING TOOLTIP ----------
            if (shownIndex != null && positions.isNotEmpty()) {
                val p = positions[shownIndex]
                val point = points[shownIndex]
                val gap = with(density) { 14.dp.toPx() }
                val shape = RoundedCornerShape(14.dp)

                Column(
                    modifier = Modifier
                        .onSizeChanged { bubbleSize = it }
                        // offset { } runs at layout time: centre the bubble over the point,
                        // sit it just above, and clamp so it never pokes out of the chart.
                        .offset {
                            IntOffset(
                                x = (p.x - bubbleSize.width / 2f).roundToInt()
                                    .coerceIn(0, (chartSize.width - bubbleSize.width).coerceAtLeast(0)),
                                y = (p.y - bubbleSize.height - gap).roundToInt().coerceAtLeast(0)
                            )
                        }
                        .clip(shape)
                        .background(Color(0xFF232B35))
                        .border(1.dp, accent.copy(alpha = 0.4f), shape)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(formatValue(point.value), style = MaterialTheme.typography.titleSmall)
                    Text(point.fullLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }

        // ---------- MONTH LABELS ----------
        // One equal-width label per slot, so each sits exactly under its point.
        // With many months, we show every Nth label so they don't crowd.
        val step = ceil(points.size / 6f).toInt().coerceAtLeast(1)
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEachIndexed { i, p ->
                Text(
                    text = if (i % step == 0) p.shortLabel else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}