package com.potplant.garage.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// A ColorScheme tells Material 3 which colour plays which role.
// Like labelling the dashboard: "this switch is for headlights".
private val GarageColorScheme = darkColorScheme(
    primary = AccentPrimary,
    secondary = AccentSecondary,
    tertiary = ElectricBlue,
    background = Background,
    surface = Surface,
    surfaceVariant = CardSurface,
    onPrimary = Background,        // text drawn ON a teal button
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary,
    error = PerformanceRed
)

@Composable
fun GarageTheme(content: @Composable () -> Unit) {
    // We always use dark: the whole identity is dark and automotive.
    // Everything inside `content` automatically inherits these colours.
    MaterialTheme(
        colorScheme = GarageColorScheme,
        content = content
    )
}