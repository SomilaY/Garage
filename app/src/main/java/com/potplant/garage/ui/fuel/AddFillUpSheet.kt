package com.potplant.garage.ui.fuel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.potplant.garage.ui.common.GarageDatePickerDialog
import com.potplant.garage.ui.common.formatDate
import com.potplant.garage.ui.theme.AccentPrimary
import com.potplant.garage.ui.theme.Background
import com.potplant.garage.ui.theme.CardSurface
import com.potplant.garage.ui.units.LocalUnits
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// Many South African phones use a comma as the decimal separator ("42,5").
// Kotlin only understands a dot, so we swap it before converting.
private fun String.toDecimalOrNull(): Double? = replace(',', '.').toDoubleOrNull()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFillUpSheet(
    currentOdometerKm: Int,
    onDismiss: () -> Unit,
    onSave: (odometerKm: Int, litres: Double, totalCost: Double, fullTank: Boolean, dateMillis: Long) -> Unit
) {
    // skipPartiallyExpanded = the sheet opens fully instead of stopping halfway.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val units = LocalUnits.current

    // Text fields hold TEXT while the user types; we convert to numbers only when validating.
    // Odometer starts pre-filled with the car's current reading, which saves typing.
    var odometer by remember { mutableStateOf(units.editable(units.distanceValue(currentOdometerKm.toDouble()), 0)) }
    var litres by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var fullTank by remember { mutableStateOf(true) }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showPicker by remember { mutableStateOf(false) }

    // null means "not a valid number (yet)".
    val odometerValue = odometer.toIntOrNull()
    val litresValue = litres.toDecimalOrNull()
    val costValue = cost.toDecimalOrNull()

    val isValid = odometerValue != null && odometerValue > 0 &&
            litresValue != null && litresValue > 0 &&
            costValue != null && costValue > 0

    // Live preview: price per litre appears as soon as both numbers are valid.
    val pricePerLitre =
        if (litresValue != null && costValue != null && litresValue > 0) costValue / litresValue else null

    // Slide the sheet away with its animation FIRST, and only then remove it from the screen.
    // (If we removed it instantly, the closing animation would never be seen.)
    fun hideThen(action: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion { action() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .navigationBarsPadding() // keep the button above the system gesture bar
                .imePadding()            // and above the keyboard
        ) {
            Text(
                "Log fill-up",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(20.dp))

            // OutlinedTextField's `label` is a "floating label": it sits inside the
            // field, then glides up to the border once you start typing.
            // Read-only: pick a date with the calendar icon rather than typing one.
            OutlinedTextField(
                value = formatDate(dateMillis),
                onValueChange = {},
                readOnly = true,
                label = { Text("Date") },
                trailingIcon = {
                    IconButton(onClick = { showPicker = true }) {
                        Icon(Icons.Filled.DateRange, contentDescription = "Pick date")
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = odometer,
                onValueChange = { odometer = it.filter(Char::isDigit) }, // digits only
                label = { Text("Odometer (${units.distanceUnit})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            // Two fields side by side, sharing the width equally.
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = litres,
                    onValueChange = { litres = it },
                    label = { Text("Fuel (${units.volumeUnit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it },
                    label = { Text("Total cost (${units.currencySymbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            // Price-per-litre preview slides in once there are valid numbers.
            AnimatedVisibility(visible = pricePerLitre != null) {
                Text(
                    text = units.currencySymbol + "%.2f per ${units.volumeUnit}".format(pricePerLitre ?: 0.0),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AccentPrimary,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }

            Spacer(Modifier.height(16.dp))

            // The full-tank switch drives the economy maths (see the explanation above).
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Filled to full", color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Needed to calculate fuel economy",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = fullTank, onCheckedChange = { fullTank = it })
            }

            Spacer(Modifier.height(24.dp))

            Button(
                // Greyed out and untappable until every field is valid.
                enabled = isValid,
                onClick = {
                    if (odometerValue != null && litresValue != null && costValue != null) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress) // a satisfying "thunk"
                        hideThen {
                            onSave(
                                units.distanceFromInput(odometerValue.toDouble()).roundToInt(),
                                units.volumeFromInput(litresValue),
                                costValue, fullTank, dateMillis
                            )
                            onDismiss()
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentPrimary,
                    contentColor = Background
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("Save fill-up", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showPicker) {
        GarageDatePickerDialog(
            initialMillis = dateMillis,
            onDismiss = { showPicker = false },
            onConfirm = { dateMillis = it }
        )
    }
}