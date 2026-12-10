package com.potplant.garage

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.ui.graphics.toArgb
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.potplant.garage.ui.AppRoot
import dagger.hilt.android.AndroidEntryPoint
import com.potplant.garage.ui.theme.Background
import com.potplant.garage.ui.theme.GarageTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            navigationBarStyle = SystemBarStyle.dark(Background.toArgb())
        ) // Keep system navigation controls legible on the dark app surface.

        setContent {
            GarageTheme {
                AppRoot()
            }
        }
    }
}