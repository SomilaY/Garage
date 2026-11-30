package com.potplant.garage

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.potplant.garage.ui.AppRoot
import dagger.hilt.android.AndroidEntryPoint
import com.potplant.garage.ui.theme.GarageTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // content draws behind the status/nav bars (the spec asks for this)

        setContent {
            GarageTheme {
                AppRoot()
            }
        }
    }
}