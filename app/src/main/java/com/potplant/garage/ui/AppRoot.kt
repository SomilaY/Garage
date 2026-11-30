package com.potplant.garage.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.potplant.garage.ui.navigation.GarageNavHost
import com.potplant.garage.ui.onboarding.IntroPager
import com.potplant.garage.ui.splash.AnimatedSplash
import com.potplant.garage.ui.onboarding.CarFormScreen
import com.potplant.garage.ui.onboarding.CarFormViewModel
import com.potplant.garage.ui.units.LocalUnits
import com.potplant.garage.ui.units.UnitsViewModel

// The bouncer at the door: no car yet -> onboarding, otherwise -> the app.
@Composable
fun AppRoot(
    viewModel: CarFormViewModel = hiltViewModel(),
    unitsViewModel: UnitsViewModel = hiltViewModel()
) {
    val hasCar by viewModel.hasCar.collectAsStateWithLifecycle()
    val units by unitsViewModel.formatter.collectAsStateWithLifecycle()

    // rememberSaveable survives screen rotation, but NOT a fresh app launch,
    // so the splash plays once per launch.
    var showSplash by rememberSaveable { mutableStateOf(true) }

    CompositionLocalProvider(LocalUnits provides units) {
        Crossfade(targetState = showSplash, label = "splash") { splashing ->
            if (splashing) {
                AnimatedSplash(onFinished = { showSplash = false })
            } else {
                Crossfade(targetState = hasCar, label = "root") { state ->
                    when (state) {
                        null -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                        false -> {
                            // New user: intro pages first, THEN the "add your car" form.
                            var introDone by rememberSaveable { mutableStateOf(false) }
                            Crossfade(targetState = introDone, label = "intro") { done ->
                                if (!done) {
                                    IntroPager(onFinish = { introDone = true })
                                } else {
                                    CarFormScreen(
                                        title = "Welcome to Garage",
                                        subtitle = "Tell us about your car to get started. Everything stays on this phone.",
                                        initial = null,
                                        submitLabel = "Add my car",
                                        onSubmit = viewModel::save
                                    )
                                }
                            }
                        }
                        true -> GarageNavHost()
                    }
                }
            }
        }
    }
}