package com.potplant.garage.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.potplant.garage.ui.theme.AccentPrimary
import com.potplant.garage.ui.theme.AccentSecondary
import com.potplant.garage.ui.theme.PerformanceRed
import kotlin.math.cos
import kotlin.math.sin

// The car is drawn in a "unit box": every coordinate below is a FRACTION of the width.
// "0.5f * s" means "halfway across". That makes the drawing scale to any screen.
// The canvas is 0.36x as tall as it is wide, so y values stay between 0 and about 0.36.
@Composable
fun HeroCar(modifier: Modifier = Modifier) {

    // ---------- ENTRANCE: drives in from the left, springy ----------
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entrance.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessVeryLow))
    }

    // ---------- ENDLESS MOTION ----------
    val transition = rememberInfiniteTransition(label = "hero")
    // bob: -1 .. +1, slow and eased (the float)
    val bob = transition.animateFloat(
        -1f, 1f, infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob"
    )
    // sheen: where the band of light is, as a fraction of the width (starts and ends off the car)
    val sheen = transition.animateFloat(
        -0.4f, 1.4f, infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart), label = "sheen"
    )
    // beam: how bright the headlight glow is
    val beam = transition.animateFloat(
        0.6f, 1f, infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "beam"
    )

    Box(modifier = modifier.aspectRatio(1f / 0.36f)) {

        // ===== LAYER 1: ambient glow + ground shadow (these stay put; the car floats above them) =====
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = size.width
            // Soft teal "studio light" behind the car.
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(AccentPrimary.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(0.5f * s, 0.2f * s), radius = 0.6f * s
                ),
                radius = 0.6f * s, center = Offset(0.5f * s, 0.2f * s)
            )
            // Shadow: when the car is HIGH (bob = -1) it's fainter; when LOW (bob = +1) it's darker.
            val strength = 0.5f + 0.15f * bob.value
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Color.Black.copy(alpha = strength), Color.Transparent),
                    center = Offset(0.5f * s, 0.335f * s), radius = 0.42f * s
                ),
                topLeft = Offset(0.08f * s, 0.30f * s), size = Size(0.84f * s, 0.06f * s)
            )
        }

        // ===== LAYER 2: the car itself =====
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                // graphicsLayer moves/fades the whole layer WITHOUT redrawing it:
                // the cheapest way to animate position and opacity.
                .graphicsLayer {
                    translationY = bob.value * 5.dp.toPx()                    // the float
                    translationX = (1f - entrance.value) * -size.width * 0.35f // slide in from the left
                    alpha = entrance.value.coerceIn(0f, 1f)                    // fade in (spring may overshoot 1)
                }
        ) {
            val s = size.width

            // --- Headlight beam (drawn first, so the car sits in front of it) ---
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(AccentSecondary.copy(alpha = 0.35f * beam.value), Color.Transparent),
                    center = Offset(0.97f * s, 0.19f * s), radius = 0.28f * s
                ),
                radius = 0.28f * s, center = Offset(0.97f * s, 0.19f * s)
            )

            // --- BODY: one closed outline, traced from the rear bumper clockwise. ---
            // lineTo = a straight edge; cubicTo = a smooth curve (two control points shape the bend).
            val body = Path().apply {
                moveTo(0.05f * s, 0.255f * s)                                                    // rear, bottom
                cubicTo(0.03f * s, 0.21f * s, 0.04f * s, 0.16f * s, 0.09f * s, 0.145f * s)       // rear bumper curves up
                lineTo(0.25f * s, 0.125f * s)                                                    // boot lid
                cubicTo(0.31f * s, 0.115f * s, 0.35f * s, 0.045f * s, 0.43f * s, 0.04f * s)      // rear window up to the roof
                lineTo(0.56f * s, 0.04f * s)                                                     // roof
                cubicTo(0.64f * s, 0.04f * s, 0.70f * s, 0.11f * s, 0.76f * s, 0.13f * s)        // windscreen sweeps down
                lineTo(0.92f * s, 0.16f * s)                                                     // bonnet
                cubicTo(0.97f * s, 0.17f * s, 0.985f * s, 0.21f * s, 0.97f * s, 0.255f * s)      // nose
                close()                                                                          // straight back along the bottom
            }
            drawPath(
                body,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF39444F), Color(0xFF171D24)),
                    startY = 0.04f * s, endY = 0.26f * s
                )
            )

            // --- GLASS ---
            val glass = Path().apply {
                moveTo(0.29f * s, 0.12f * s)
                cubicTo(0.33f * s, 0.11f * s, 0.36f * s, 0.06f * s, 0.43f * s, 0.055f * s)
                lineTo(0.55f * s, 0.055f * s)
                cubicTo(0.62f * s, 0.055f * s, 0.66f * s, 0.10f * s, 0.71f * s, 0.12f * s)
                close()
            }
            drawPath(
                glass,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF1B232C), Color(0xFF0B0E12)),
                    startY = 0.055f * s, endY = 0.12f * s
                )
            )

            // --- WHEELS: a dark arch, then the tyre, then the rim with spokes and a teal cap. ---
            fun wheel(cx: Float) {
                val c = Offset(cx * s, 0.265f * s)
                drawCircle(Color(0xFF0A0C0F), radius = 0.078f * s, center = Offset(cx * s, 0.255f * s)) // wheel arch
                drawCircle(Color(0xFF05070A), radius = 0.066f * s, center = c)                           // tyre
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF8A94A0), Color(0xFF3A434D)), center = c, radius = 0.045f * s),
                    radius = 0.045f * s, center = c                                                      // rim
                )
                // Five spokes, 72° apart (5 x 72° = a full turn).
                for (i in 0 until 5) {
                    val angle = Math.toRadians((i * 72.0))
                    drawLine(
                        Color(0xFF1B222A),
                        start = c,
                        end = Offset(c.x + 0.042f * s * cos(angle).toFloat(), c.y + 0.042f * s * sin(angle).toFloat()),
                        strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round
                    )
                }
                drawCircle(AccentPrimary, radius = 0.012f * s, center = c)                               // centre cap
            }
            wheel(0.24f)
            wheel(0.76f)

            // --- LIGHTS ---
            drawRoundRect(
                AccentSecondary, topLeft = Offset(0.935f * s, 0.165f * s),
                size = Size(0.035f * s, 0.012f * s), cornerRadius = CornerRadius(4.dp.toPx())
            )
            drawRoundRect(
                PerformanceRed, topLeft = Offset(0.045f * s, 0.17f * s),
                size = Size(0.03f * s, 0.012f * s), cornerRadius = CornerRadius(4.dp.toPx())
            )

            // --- DYNAMIC LIGHTING: a diagonal band of light sweeping over the bodywork. ---
            // clipPath(body) = "only paint inside the car's outline", so the light never spills onto the background.
            clipPath(body) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent),
                        start = Offset((sheen.value - 0.12f) * s, 0f),
                        end = Offset((sheen.value + 0.12f) * s, 0.2f * s)
                    )
                )
            }

            // --- A thin glassy outline to finish ---
            drawPath(body, color = Color.White.copy(alpha = 0.14f), style = Stroke(1.dp.toPx()))
        }
    }
}