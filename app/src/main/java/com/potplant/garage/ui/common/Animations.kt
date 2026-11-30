package com.potplant.garage.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay

// STAGGERED ENTRANCE
// Like dealing cards one at a time instead of throwing the whole deck on the table.
// Each item waits (index x 80ms), then fades in while sliding up slightly.
@Composable
fun StaggeredEntrance(
    index: Int,                       // 0 for the first item, 1 for the second, etc.
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }

    // LaunchedEffect runs once when this item first appears on screen.
    LaunchedEffect(Unit) {
        delay(index * 80L)  // later items wait longer = the "stagger"
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(450)) +
                slideInVertically(tween(450)) { fullHeight -> fullHeight / 4 }
    ) {
        content()
    }
}

// COUNT-UP NUMBER
// Like an odometer: the number rolls from 0 up to the real value.
@Composable
fun CountUpText(
    target: Int,
    suffix: String,
    style: TextStyle,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    // animateIntAsState smoothly changes a number toward its target.
    // Because it starts at 0 and we hand it `target`, it counts up on first show.
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    val animated by animateIntAsState(
        targetValue = if (started) target else 0,
        animationSpec = tween(durationMillis = 1200),
        label = "countUp"
    )
    Text(text = "$animated$suffix", style = style, color = color)
}

// Like CountUpText but for decimals (8.4 L/100 km, R2.35 per km).
// When `target` CHANGES (e.g. after saving a fill-up), it rolls smoothly
// from the old value to the new one. This is our animated statistics update.
@Composable
fun CountUpDecimal(
    target: Float,
    style: TextStyle,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = "",
    decimals: Int = 1,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    // Starting at 0 and flipping `started` gives the first-appearance count-up.
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    val animated by animateFloatAsState(
        targetValue = if (started) target else 0f,
        animationSpec = tween(durationMillis = 1000),
        label = "countUpDecimal"
    )
    Text(
        text = prefix + "%.${decimals}f".format(animated) + suffix,
        style = style,
        color = color,
        modifier = modifier
    )
}