package com.potplant.garage.ui.theme

import androidx.compose.ui.graphics.Color

// Think of this file as the paint shop catalogue.
// Every colour in the app comes from here, never typed inline,
// so changing the look later means editing one file.

// --- Backgrounds (darkest to lightest, like layers of depth) ---
val Background = Color(0xFF0A0C0F)   // the "road": deepest layer
val Surface = Color(0xFF11151A)      // one step up
val CardSurface = Color(0xFF171D24)  // floating cards sit on top

// --- Accents ---
val AccentPrimary = Color(0xFF00D1B2)   // signature teal
val AccentSecondary = Color(0xFF5EEAD4) // lighter teal for highlights
val ElectricBlue = Color(0xFF4DA3FF)
val PerformanceRed = Color(0xFFFF4E5D)  // warnings / urgent deadlines
val SuccessGreen = Color(0xFF00E676)

// --- Text ---
val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFA5ADB8)

val WarningAmber = Color(0xFFFFB020)   // between green (healthy) and red (replace)