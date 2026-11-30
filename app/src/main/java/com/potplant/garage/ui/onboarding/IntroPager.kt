package com.potplant.garage.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.potplant.garage.ui.common.SpeedoGauge
import com.potplant.garage.ui.common.PrivacyPolicyDialog
import com.potplant.garage.ui.theme.*
import kotlinx.coroutines.launch

private data class IntroPage(val title: String, val body: String)

private val introPages = listOf(
    IntroPage("Every mile, remembered", "Log fuel, services and tyres in seconds, then watch your trends take shape."),
    IntroPage("Never miss a deadline", "Insurance, licence, roadworthy and warranty. Garage counts down so you don't have to."),
    IntroPage("Yours alone", "No account. No cloud. No subscription. Everything stays on this phone.")
)

@Composable
fun IntroPager(onFinish: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { introPages.size })
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == introPages.lastIndex
    var showPrivacyPolicy by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onFinish) { Text("Skip", color = TextSecondary) }
        }

        // The swipeable area. Each "page" is one screen of the intro.
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { index ->
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                when (index) {
                    0 -> GaugeArt()
                    1 -> RingsArt()
                    else -> ShieldArt()
                }
                Spacer(Modifier.height(40.dp))
                Text(
                    introPages[index].title,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    introPages[index].body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Page dots: the current one stretches into a pill.
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(introPages.size) { i ->
                val selected = pagerState.currentPage == i
                val width by animateDpAsState(if (selected) 24.dp else 8.dp, label = "dotWidth")
                val color by animateColorAsState(
                    if (selected) AccentPrimary else Color.White.copy(alpha = 0.2f), label = "dotColor"
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
                if (isLast) onFinish()
                else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
            },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary, contentColor = Background),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text(if (isLast) "Get started" else "Next", style = MaterialTheme.typography.titleMedium)
        }
        TextButton(
            onClick = { showPrivacyPolicy = true },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) { Text("Privacy policy", color = TextSecondary) }
    }

    if (showPrivacyPolicy) PrivacyPolicyDialog(onDismiss = { showPrivacyPolicy = false })
}

// ---------------------------------------------------------------------------
// Page 1: a speedometer whose needle drifts up and down forever.
// ---------------------------------------------------------------------------
@Composable
private fun GaugeArt() {
    val needle = rememberInfiniteTransition(label = "gauge").animateFloat(
        initialValue = 0.2f, targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "needle"
    )
    SpeedoGauge(progress = needle.value, modifier = Modifier.size(200.dp))
}

// ---------------------------------------------------------------------------
// Page 2: three glowing countdown rings (teal -> amber -> red, just like the Renewals cards).
// ---------------------------------------------------------------------------
@Composable
private fun RingsArt() {
    val pulse = rememberInfiniteTransition(label = "rings").animateFloat(
        initialValue = 0.95f, targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    Canvas(
        modifier = Modifier
            .size(200.dp)
            // Reading pulse.value here (not in composition) = a cheap "breathing" effect.
            .graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }
    ) {
        val colors = listOf(AccentPrimary, WarningAmber, PerformanceRed)
        val sweeps = listOf(300f, 200f, 110f)   // how much of each ring is filled
        colors.forEachIndexed { i, color ->
            val inset = 8.dp.toPx() + i * 26.dp.toPx() // each ring sits inside the previous one
            val topLeft = Offset(inset, inset)
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            // A wide, faint copy underneath gives the glow...
            drawArc(color.copy(alpha = 0.15f), -90f, sweeps[i], false, topLeft, arcSize,
                style = Stroke(22.dp.toPx(), cap = StrokeCap.Round))
            // ...and the crisp ring on top. -90° = start at 12 o'clock.
            drawArc(color, -90f, sweeps[i], false, topLeft, arcSize,
                style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

// ---------------------------------------------------------------------------
// Page 3: a shield with a padlock, glowing softly.
// ---------------------------------------------------------------------------
@Composable
private fun ShieldArt() {
    val glow = rememberInfiniteTransition(label = "shield").animateFloat(
        initialValue = 0.25f, targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow"
    )
    Canvas(modifier = Modifier.size(200.dp)) {
        val w = size.width
        val h = size.height

        // The shield outline: a point at the top, curving down to a point at the bottom.
        val shield = Path().apply {
            moveTo(0.5f * w, 0.05f * h)
            lineTo(0.85f * w, 0.18f * h)
            cubicTo(0.85f * w, 0.55f * h, 0.72f * w, 0.80f * h, 0.5f * w, 0.95f * h)
            cubicTo(0.28f * w, 0.80f * h, 0.15f * w, 0.55f * h, 0.15f * w, 0.18f * h)
            close()
        }
        drawPath(shield, brush = Brush.verticalGradient(listOf(AccentPrimary.copy(alpha = glow.value), Color.Transparent)))
        drawPath(shield, color = AccentPrimary, style = Stroke(3.dp.toPx()))

        // The padlock: a curved shackle on top of a solid body.
        drawArc(
            color = AccentSecondary, startAngle = 180f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(0.42f * w, 0.30f * h), size = Size(0.16f * w, 0.20f * h),
            style = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
        )
        drawRoundRect(
            color = AccentSecondary,
            topLeft = Offset(0.38f * w, 0.40f * h), size = Size(0.24f * w, 0.20f * h),
            cornerRadius = CornerRadius(6.dp.toPx())
        )
        drawCircle(Background, radius = 0.025f * w, center = Offset(0.5f * w, 0.49f * h)) // keyhole
    }
}