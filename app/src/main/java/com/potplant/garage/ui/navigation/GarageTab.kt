package com.potplant.garage.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector

// One entry per tab. Defining them in ONE place means the bottom bar
// and the navigation map both read from the same list, so they can't disagree.
// (Like a menu card: the kitchen and the waiters use the same copy.)
enum class GarageTab(
    val route: String,       // the "address" of the screen
    val label: String,       // text under the icon
    val icon: ImageVector
) {
    HOME("home", "Home", Icons.Filled.Home),
    FUEL("fuel", "Fuel", Icons.Filled.LocalGasStation),
    SERVICE("service", "Service", Icons.Filled.Build),
    STATS("stats", "Stats", Icons.Filled.BarChart),
    PROFILE("profile", "Profile", Icons.Filled.Person)
}