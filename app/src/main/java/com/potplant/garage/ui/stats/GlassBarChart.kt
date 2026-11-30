package com.potplant.garage.ui.stats

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.potplant.garage.ui.theme.TextSecondary
import kotlinx.coroutines.delay

data class BarItem(val label: String, val value: Float)

// A row of bars that GROW UP from the floor one after another (staggered), with a little spring.
@Composable
fun GlassBarChart(
    bars: List<BarItem>,
    accent: Color,
    formatValue: (Float) -> String,
    modifier: Modifier = Modifier
) {
    val maxValue = bars.maxOfOrNull { it.value } ?: 0f

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        bars.forEachIndexed { index, bar ->
            GlassBar(
                bar = bar,
                index = index,
                // 0..1 = how tall this bar is compared with the tallest one.
                targetFraction = if (maxValue > 0f) bar.value / maxValue else 0f,
                accent = accent,
                formatValue = formatValue,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun GlassBar(
    bar: BarItem,
    index: Int,
    targetFraction: Float,
    accent: Color,
    formatValue: (Float) -> String,
    modifier: Modifier = Modifier
) {
    // Starts at 0 (flat on the floor) and springs up to its target height.
    val progress = remember { Animatable(0f) }
    LaunchedEffect(targetFraction) {
        delay(index * 90L) // each bar waits a bit longer than the one before = the "stagger"
        progress.animateTo(
            targetFraction,
            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
        )
    }

    // Round at the top, nearly square at the bottom, like a glass pillar standing on a shelf.
    val shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 4.dp, bottomEnd = 4.dp)

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        // A fixed-height "stage". Content hugs the BOTTOM, so every bar shares the same floor.
        Box(
            modifier = Modifier.fillMaxWidth().height(170.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // The value rides on top of the bar as it grows.
                Text(
                    text = formatValue(bar.value),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.62f)
                        .height((130.dp * progress.value).coerceAtLeast(3.dp))
                        .clip(shape)
                        // THE GLASS LOOK, in two layers:
                        // 1) body: colour that is strong at the top and fades to see-through below,
                        .background(
                            Brush.verticalGradient(
                                listOf(accent.copy(alpha = 0.85f), accent.copy(alpha = 0.15f))
                            )
                        )
                        // 2) edge: a bright "light catches the top rim" outline that fades out.
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.04f))
                            ),
                            shape = shape
                        )
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(bar.label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    }
}

// A pill-shaped bar split into coloured portions, for "how is it divided?".
// Pass pairs of (amount, colour). The widths are proportional to the amounts.
@Composable
fun GlassSplitBar(
    segments: List<Pair<Float, Color>>,
    modifier: Modifier = Modifier
) {
    // Fills in from the left, like a progress bar.
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(segments) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }

    // `weight` must be above zero, so segments with nothing in them are left out.
    val visible = segments.filter { it.first > 0f }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.06f)) // the empty "track"
    ) {
        if (visible.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxHeight().fillMaxWidth(reveal.value)) {
                visible.forEach { (amount, color) ->
                    Box(
                        modifier = Modifier
                            .weight(amount)          // wider amount = wider slice
                            .fillMaxHeight()
                            .background(
                                Brush.verticalGradient(listOf(color.copy(alpha = 0.95f), color.copy(alpha = 0.45f)))
                            )
                    )
                }
            }
        }
    }
}