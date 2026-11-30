package com.potplant.garage.ui.profile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.potplant.garage.domain.model.Car
import com.potplant.garage.ui.common.StaggeredEntrance
import com.potplant.garage.ui.common.PrivacyPolicyDialog
import com.potplant.garage.ui.common.formatDate
import com.potplant.garage.ui.theme.*
import com.potplant.garage.ui.units.UnitsPicker
import com.potplant.garage.ui.units.UnitsViewModel
import com.potplant.garage.ui.units.LocalUnits
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId

@Composable
fun ProfileScreen(
    onEdit: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val unitsViewModel: UnitsViewModel = hiltViewModel()
    val unitSettings by unitsViewModel.settings.collectAsStateWithLifecycle()
    val units = LocalUnits.current
    val car = state.car
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    val remindersEnabled by viewModel.remindersEnabled.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Enable reminders only after notification permission has been granted.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> viewModel.setRemindersEnabled(granted) }

    // Until the car loads there's nothing to show. (Never happens for long.)
    if (car != null) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

            StaggeredEntrance(index = 0) { PassportHero(car) }

            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(Modifier.height(8.dp))

                StaggeredEntrance(index = 1) {
                    PassportCard("Specifications") {
                        PassportRow("Year", car.year.toString())
                        PassportRow("Make", car.make)
                        PassportRow("Model", car.model)
                        PassportRow("VIN", car.vin.ifBlank { "—" }, monospace = true)
                        PassportRow("Registration", car.registration.ifBlank { "—" })
                        PassportRow("Fuel tank", units.volume(car.fuelTankLitres))
                    }
                }

                StaggeredEntrance(index = 2) {
                    PassportCard("Purchase") {
                        PassportRow("Purchased", formatDate(car.purchaseDateMillis))
                        PassportRow("Price", units.money(car.purchasePrice))
                        PassportRow("Odometer at purchase", units.distance(car.purchaseOdometerKm.toDouble()))
                    }
                }

                StaggeredEntrance(index = 3) {
                    PassportCard("Ownership") {
                        PassportRow("Time owned", timeOwned(car.purchaseDateMillis))
                        PassportRow("Distance owned", units.distance((car.currentOdometerKm - car.purchaseOdometerKm).coerceAtLeast(0).toDouble()))
                        PassportRow("Current mileage", units.distance(car.currentOdometerKm.toDouble()))
                        PassportRow("Fill-ups logged", state.fillUpCount.toString())
                        PassportRow("Service jobs logged", state.serviceCount.toString())
                    }
                }

                StaggeredEntrance(index = 4) {
                    PassportCard("Service plan") {
                        PassportRow("Every", units.distance(car.serviceIntervalKm.toDouble()))
                        PassportRow("or every", "${car.serviceIntervalMonths} months")
                        Text(
                            "Whichever comes first.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                StaggeredEntrance(index = 5) {
                    PassportCard("Units & currency") {
                        UnitsPicker(
                            settings = unitSettings,
                            onSystemChange = unitsViewModel::setSystem,
                            onCurrencyChange = unitsViewModel::setCurrency
                        )
                        Text(
                            "This only changes how numbers are shown. Nothing is converted or lost.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }

                StaggeredEntrance(index = 6) {
                    PassportCard("Reminders") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Smart reminders")
                                Text(
                                    "Renewals, service and mileage checks, reviewed about once a day.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = remindersEnabled,
                                onCheckedChange = { wantOn ->
                                    val needsPermission = Build.VERSION.SDK_INT >= 33 &&
                                            ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS
                                            ) != PackageManager.PERMISSION_GRANTED
                                    when {
                                        !wantOn -> viewModel.setRemindersEnabled(false)
                                        needsPermission -> permissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS
                                        )
                                        else -> viewModel.setRemindersEnabled(true)
                                    }
                                }
                            )
                        }
                        val isDebuggable = context.applicationInfo.flags and
                                android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0
                        if (isDebuggable && remindersEnabled) {
                            TextButton(onClick = viewModel::checkRemindersNow) {
                                Text("Run a check now")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onEdit,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary, contentColor = Background),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text("Edit vehicle") }

                TextButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) { Text("Delete vehicle", color = PerformanceRed) }

                TextButton(
                    onClick = { showPrivacyPolicy = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) { Text("Privacy policy", color = TextSecondary) }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showPrivacyPolicy) PrivacyPolicyDialog(onDismiss = { showPrivacyPolicy = false })

    // Deleting is permanent and wipes everything, so we always ask first.
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete this vehicle?") },
            text = {
                Text(
                    "This permanently removes the vehicle and all of its fill-ups, service records, " +
                            "tyre readings and renewal dates. This can't be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.deleteCar()
                }) { Text("Delete everything", color = PerformanceRed) }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } }
        )
    }
}

// ---------------------------------------------------------------------------
// The passport's cover: title, car name, and a number plate.
// ---------------------------------------------------------------------------
@Composable
private fun PassportHero(car: Car) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
            // Same soft teal glow as the Home hero, so the two screens feel related.
            .background(Brush.verticalGradient(listOf(AccentPrimary.copy(alpha = 0.18f), Background))),
        contentAlignment = Alignment.BottomStart
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                "DIGITAL PASSPORT",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                letterSpacing = 3.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(car.displayName, style = MaterialTheme.typography.headlineLarge)

            // A little number plate, only if a registration was entered.
            if (car.registration.isNotBlank()) {
                val plateShape = RoundedCornerShape(8.dp)
                Box(
                    modifier = Modifier
                        .padding(top = 14.dp)
                        .clip(plateShape)
                        .background(Color(0xFFEDEDED))
                        .border(2.dp, Color(0xFF111111), plateShape)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        car.registration,
                        color = Color(0xFF111111),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                }
            }
        }
    }
}

// A titled glass "page" of the passport.
@Composable
private fun PassportCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

// "Label ............ value". The VIN uses a monospace font so characters line up like a stamped plate.
@Composable
private fun PassportRow(label: String, value: String, monospace: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextSecondary)
        Text(
            text = value,
            fontFamily = if (monospace) FontFamily.Monospace else null
        )
    }
}

// "1 yr 3 mo", "2 mo 10 d", "12 days". Period works in calendar years/months/days.
private fun timeOwned(purchaseMillis: Long): String {
    val start = Instant.ofEpochMilli(purchaseMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    if (start.isAfter(today)) return "—"          // purchase date in the future: nothing sensible to show
    if (start == today) return "Today"
    val period = Period.between(start, today)
    return when {
        period.years > 0 -> "${period.years} yr ${period.months} mo"
        period.months > 0 -> "${period.months} mo ${period.days} d"
        else -> "${period.days} days"
    }
}