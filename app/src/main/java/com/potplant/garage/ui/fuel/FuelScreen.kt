package com.potplant.garage.ui.fuel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.potplant.garage.domain.model.FuelEntry
import com.potplant.garage.domain.model.FuelSummary
import com.potplant.garage.ui.common.CountUpDecimal
import com.potplant.garage.ui.components.DashboardCard
import com.potplant.garage.ui.theme.AccentPrimary
import com.potplant.garage.ui.theme.Background
import com.potplant.garage.ui.theme.CardSurface
import com.potplant.garage.ui.units.LocalUnits
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelScreen(viewModel: FuelViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showSheet by remember { mutableStateOf(false) }

    // Box lets us float the button ON TOP of the scrolling list.
    Box(modifier = Modifier.fillMaxSize()) {

        // LazyColumn only builds the rows currently on screen, so it stays smooth
        // with hundreds of fill-ups. Bottom padding keeps the last row above the button.
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Fuel",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            item { SummaryGrid(state.summary) }
            item {
                Text(
                    "Fill-ups",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (state.entries.isEmpty()) {
                item {
                    Text(
                        "No fill-ups yet.\nTap “Log fill-up” after your next visit to the pump.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // `key` tells Compose which row is which, so new rows animate in
                // instead of the whole list redrawing.
                items(state.entries, key = { it.id }) { entry ->
                    FuelEntryCard(entry, modifier = Modifier.animateItem())
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showSheet = true },
            containerColor = AccentPrimary,
            contentColor = Background,
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Log fill-up") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        )
    }

    // The sheet exists only while showSheet is true.
    if (showSheet) {
        AddFillUpSheet(
            currentOdometerKm = state.currentOdometerKm,
            onDismiss = { showSheet = false },
            onSave = viewModel::addFillUp
        )
    }
}

// The 2 x 2 totals. Because they use CountUpDecimal, every number rolls to its
// new value after a save. That's the "animated statistics update".
@Composable
private fun SummaryGrid(summary: FuelSummary) {
    val units = LocalUnits.current
    val big = MaterialTheme.typography.headlineSmall

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardCard("Total Spend", modifier = Modifier.weight(1f)) {
                CountUpDecimal(summary.totalSpend.toFloat(), big, prefix = units.currencySymbol, decimals = 0)
            }
            DashboardCard("Fuel Added", modifier = Modifier.weight(1f)) {
                CountUpDecimal(units.volumeValue(summary.totalLitres).toFloat(), big, suffix = " ${units.volumeUnit}", decimals = 1)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardCard("Avg Economy", modifier = Modifier.weight(1f)) {
                // Null = not enough data yet, so show a dash rather than a fake 0.
                summary.averageEconomy?.let {
                    CountUpDecimal(units.economyValue(it).toFloat(), big, suffix = " ${units.economyUnit}", decimals = 1, color = AccentPrimary)
                } ?: Text("—", style = big, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            DashboardCard("Cost per ${units.distanceUnit}", modifier = Modifier.weight(1f)) {
                summary.costPerKm?.let {
                    CountUpDecimal(units.costPerDistanceValue(it).toFloat(), big, prefix = units.currencySymbol, decimals = 2)
                } ?: Text("—", style = big, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// One fill-up row.
@Composable
private fun FuelEntryCard(entry: FuelEntry, modifier: Modifier = Modifier) {
    val units = LocalUnits.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        formatDate(entry.dateMillis),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        units.distance(entry.odometerKm.toDouble()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    units.money(entry.totalCost, decimals = 2),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                "${units.volume(entry.litres)} · ${units.pricePerVolume(entry.pricePerLitre)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Economy line only when it could be calculated.
            entry.economyLPer100Km?.let { economy ->
                Spacer(Modifier.height(4.dp))
                Text(
                    "${units.economy(economy)} · ${units.distance((entry.distanceSincePreviousKm ?: 0).toDouble())} since last fill-up",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AccentPrimary
                )
            }
        }
    }
}

// "24 Nov 2026" style date, using the phone's own language settings.
private fun formatDate(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))