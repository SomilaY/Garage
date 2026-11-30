package com.potplant.garage.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.potplant.garage.ui.components.GarageMark
import com.potplant.garage.ui.theme.Background
import com.potplant.garage.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun AnimatedSplash(onFinished: () -> Unit) {
    val textReveal = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        textReveal.animateTo(1f, tween(700))
        delay(500)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GarageMark(modifier = Modifier.size(176.dp))
            Spacer(Modifier.height(28.dp))
            Text(
                text = "GARAGE",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = textReveal.value),
                letterSpacing = (4f + 12f * (1f - textReveal.value)).sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Your car, beautifully kept",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary.copy(alpha = textReveal.value)
            )
        }
    }
}
