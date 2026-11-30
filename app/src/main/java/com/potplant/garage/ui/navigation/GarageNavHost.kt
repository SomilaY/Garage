package com.potplant.garage.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.potplant.garage.ui.home.HomeScreen
import com.potplant.garage.ui.tyres.TyreScreen
import com.potplant.garage.ui.renewals.RenewalsScreen
import com.potplant.garage.ui.service.ServiceScreen
import com.potplant.garage.ui.fuel.FuelScreen
import com.potplant.garage.ui.stats.StatsScreen
import com.potplant.garage.ui.profile.ProfileScreen
import com.potplant.garage.ui.onboarding.EditCarRoute
import com.potplant.garage.ui.theme.AccentPrimary
import com.potplant.garage.ui.theme.Surface
import com.potplant.garage.ui.theme.TextSecondary

const val ROUTE_TYRES = "tyres" // a screen that is NOT in the bottom bar
const val ROUTE_RENEWALS = "renewals" // a screen that is NOT in the bottom bar

const val ROUTE_EDIT_CAR = "edit_car"

@Composable
fun GarageNavHost() {
    // The navController is the driver: it knows which screen we're on
    // and how to get to any other.
    val navController = rememberNavController()

    // Watch which screen is showing, so the bottom bar can highlight the right tab.
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Screens that aren't tabs still highlight the tab they were reached from.
    val parentTab = when (currentRoute) {
        ROUTE_TYRES, ROUTE_RENEWALS -> GarageTab.HOME
        ROUTE_EDIT_CAR -> GarageTab.PROFILE
        else -> null
    }

    // Scaffold = the standard page frame: a slot for the bottom bar and a slot for content.
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = Surface) {
                // Loop over our enum: one bar item per tab.
                GarageTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route || parentTab == tab,
                        onClick = {
                            navController.navigate(tab.route) {
                                // These three lines make tabs behave like real tabs:
                                // 1) don't pile up a new copy of Home every time we go back
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true // 2) remember each tab's scroll position
                                }
                                launchSingleTop = true  // don't stack duplicates if tapped twice
                                restoreState = true     // 3) bring back what we saved
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        // Teal when selected, grey otherwise, with a soft teal "pill" behind the active icon.
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentPrimary,
                            selectedTextColor = AccentPrimary,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = AccentPrimary.copy(alpha = 0.16f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        // innerPadding stops our content from hiding behind the bottom bar.
        NavHost(
            navController = navController,
            startDestination = GarageTab.HOME.route,
            modifier = Modifier.padding(innerPadding),
            // Forward navigation glides in subtly; back navigation reverses the handoff.
            enterTransition = { fadeIn(tween(250)) + slideInHorizontally(tween(300)) { it / 12 } },
            exitTransition = { fadeOut(tween(150)) },
            popEnterTransition = { fadeIn(tween(250)) },
            popExitTransition = { fadeOut(tween(150)) + slideOutHorizontally(tween(250)) { it / 12 } }
        ) {
            // The map: "when the address is X, show screen Y".
            composable(GarageTab.HOME.route) {
                HomeScreen(
                    onOpenTyres = { navController.navigate(ROUTE_TYRES) },
                    onOpenRenewals = { navController.navigate(ROUTE_RENEWALS) }
                )
            }
            composable(GarageTab.FUEL.route) { FuelScreen() }
            composable(GarageTab.SERVICE.route) { ServiceScreen() }
            composable(GarageTab.STATS.route) { StatsScreen() }   // was PlaceholderScreen("Statistics")
            composable(GarageTab.PROFILE.route) {
                ProfileScreen(onEdit = { navController.navigate(ROUTE_EDIT_CAR) })
            }
            composable(ROUTE_TYRES) {
                TyreScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_RENEWALS) {
                RenewalsScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_EDIT_CAR) {
                EditCarRoute(onDone = { navController.popBackStack() })
            }
        }
    }
}