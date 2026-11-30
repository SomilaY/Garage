package com.potplant.garage.ui.home


import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.potplant.garage.domain.model.NextService
import com.potplant.garage.domain.model.RenewalStatus
import com.potplant.garage.ui.common.CountUpDecimal
import com.potplant.garage.ui.common.CountUpText
import com.potplant.garage.ui.common.StaggeredEntrance
import com.potplant.garage.ui.components.DashboardCard
import com.potplant.garage.ui.components.HeroCar
import com.potplant.garage.ui.theme.*
import com.potplant.garage.ui.units.LocalUnits
import kotlin.math.roundToInt
import com.potplant.garage.ui.home.HomeViewModel

@Composable
fun HomeScreen(
    onOpenTyres: () -> Unit = {},
    onOpenRenewals: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val units = LocalUnits.current
    var showOdometerDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState)) {

        // ---------- HERO ----------
        StaggeredEntrance(index = 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(AccentPrimary.copy(alpha = 0.18f), MaterialTheme.colorScheme.background)
                        )
                    )
            ) {
                HeroCar(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 64.dp)
                        .padding(horizontal = 16.dp)
                        .graphicsLayer {
                            translationY = scrollState.value * 0.5f
                            alpha = (1f - scrollState.value / 500f).coerceIn(0f, 1f)
                        }
                )

                Column(modifier = Modifier.align(Alignment.BottomStart).padding(24.dp)) {
                    Text(
                        "MY GARAGE",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = state.car?.displayName ?: "",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    state.car?.let { car ->
                        Spacer(Modifier.height(12.dp))
                        OdometerChip(km = car.currentOdometerKm, onClick = { showOdometerDialog = true })
                    }
                }
            }
        }

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(20.dp))
            SectionTitle("Vehicle Health")
            Spacer(Modifier.height(12.dp))

            // ---------- HEALTH CARDS ----------
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StaggeredEntrance(index = 1, modifier = Modifier.weight(1f)) {
                    DashboardCard("Est. Fuel Level") {
                        val level = state.fuelLevelPercent
                        if (level == null) {
                            // No full tank logged yet, or no measured economy yet.
                            Text("—", style = MaterialTheme.typography.headlineMedium, color = TextSecondary)
                        } else {
                            FuelLevelValue(level)
                        }
                    }
                }
                StaggeredEntrance(index = 2, modifier = Modifier.weight(1f)) {
                    DashboardCard("Days Until Service") {
                        state.nextService?.let { ServiceValue(it) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StaggeredEntrance(index = 3, modifier = Modifier.weight(1f)) {
                    DashboardCard("Insurance", onClick = onOpenRenewals) {
                        val (text, textColor) = when (state.insurance?.status) {
                            null, RenewalStatus.NOT_SET -> "Not set" to TextSecondary
                            RenewalStatus.OVERDUE -> "Expired" to PerformanceRed
                            RenewalStatus.URGENT, RenewalStatus.SOON -> "Expiring" to WarningAmber
                            RenewalStatus.OK -> "Active" to SuccessGreen
                        }
                        Text(text, style = MaterialTheme.typography.headlineMedium, color = textColor)
                    }
                }
                StaggeredEntrance(index = 4, modifier = Modifier.weight(1f)) {
                    DashboardCard("Tyre Health", onClick = onOpenTyres) {
                        state.tyreHealthPercent?.let {
                            CountUpText(it, "%", MaterialTheme.typography.headlineMedium, AccentPrimary)
                        } ?: Text("—", style = MaterialTheme.typography.headlineMedium, color = TextSecondary)
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
            SectionTitle("Quick Stats")
            Spacer(Modifier.height(12.dp))

            // ---------- QUICK STATS ----------
            val statStyle = MaterialTheme.typography.titleLarge
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StaggeredEntrance(index = 5, modifier = Modifier.weight(1f)) {
                    DashboardCard("Distance Driven") {
                        CountUpText(units.distanceValue(state.distanceDrivenKm.toDouble()).roundToInt(), " ${units.distanceUnit}", statStyle)
                    }
                }
                StaggeredEntrance(index = 6, modifier = Modifier.weight(1f)) {
                    DashboardCard("Fuel Spend") {
                        CountUpDecimal(state.fuelSpend.toFloat(), statStyle, prefix = units.currencySymbol, decimals = 0)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StaggeredEntrance(index = 7, modifier = Modifier.weight(1f)) {
                    DashboardCard("Avg Economy") {
                        state.avgEconomy?.let {
                            CountUpDecimal(units.economyValue(it).toFloat(), statStyle, suffix = " ${units.economyUnit}", decimals = 1)
                        } ?: Text("—", style = statStyle, color = TextSecondary)
                    }
                }
                StaggeredEntrance(index = 8, modifier = Modifier.weight(1f)) {
                    DashboardCard("Service Costs") {
                        CountUpDecimal(state.serviceSpend.toFloat(), statStyle, prefix = units.currencySymbol, decimals = 0)
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }

    if (showOdometerDialog) {
        state.car?.let { car ->
            OdometerDialog(
                currentKm = car.currentOdometerKm,
                onDismiss = { showOdometerDialog = false },
                onSave = viewModel::updateOdometer
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Card contents
// ---------------------------------------------------------------------------

// The big percentage plus a slim bar. Turns amber when low, red when nearly empty.
@Composable
private fun FuelLevelValue(percent: Int) {
    val color = when {
        percent <= 10 -> PerformanceRed
        percent <= 25 -> WarningAmber
        else -> ElectricBlue
    }
    Column {
        CountUpText(percent, "%", MaterialTheme.typography.headlineMedium, color)
        Spacer(Modifier.height(10.dp))
        SlimBar(fraction = percent / 100f, color = color)
    }
}

// Days until the next service, with the distance left underneath.
@Composable
private fun ServiceValue(next: NextService) {
    val units = LocalUnits.current
    val color = when (next.status) {
        RenewalStatus.OVERDUE, RenewalStatus.URGENT -> PerformanceRed
        RenewalStatus.SOON -> WarningAmber
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column {
        if (next.status == RenewalStatus.OVERDUE) {
            // Overdue by date OR by distance: either way it's time.
            Text("Overdue", style = MaterialTheme.typography.headlineMedium, color = color)
        } else {
            CountUpText(next.daysRemaining.toInt(), " days", MaterialTheme.typography.headlineMedium, color)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (next.kmRemaining >= 0) "${units.distance(next.kmRemaining.toDouble())} left"
            else "${units.distance(-next.kmRemaining.toDouble())} over",
            style = MaterialTheme.typography.bodySmall,
            color = if (next.kmRemaining < 0) PerformanceRed else TextSecondary
        )
    }
}

// A thin progress bar that fills in smoothly when it appears or its value changes.
@Composable
private fun SlimBar(fraction: Float, color: Color) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val animated by animateFloatAsState(if (started) fraction else 0f, tween(1000), label = "bar")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.08f)) // the empty track
    ) {
        Box(modifier = Modifier.fillMaxWidth(animated).fillMaxHeight().background(color))
    }
}

// ---------------------------------------------------------------------------
// Odometer chip + dialog
// ---------------------------------------------------------------------------

// "24 900 km · Update", a pill on the hero.
@Composable
private fun OdometerChip(km: Int, onClick: () -> Unit) {
    val units = LocalUnits.current
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(units.distance(km.toDouble()), style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.width(10.dp))
        Text("Update", style = MaterialTheme.typography.labelLarge, color = AccentPrimary)
    }
}

@Composable
private fun OdometerDialog(
    currentKm: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    val units = LocalUnits.current
    var text by remember { mutableStateOf(units.editable(units.distanceValue(currentKm.toDouble()), 0)) }
    val newKm = text.toIntOrNull()?.let { units.distanceFromInput(it.toDouble()).roundToInt() }
    // The odometer may only go UP here. Corrections live in Profile -> Edit vehicle.
    val valid = newKm != null && newKm > currentKm

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update odometer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter(Char::isDigit) },
                    label = { Text("Current reading (${units.distanceUnit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Text(
                    "To correct a mistake, use Edit vehicle on the Profile tab.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    if (newKm != null) onSave(newKm)
                    onDismiss()
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground
    )
}