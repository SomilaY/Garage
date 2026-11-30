package com.potplant.garage.ui.service

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.potplant.garage.ui.theme.AccentPrimary
import com.potplant.garage.ui.theme.Background
import com.potplant.garage.ui.theme.CardSurface
import com.potplant.garage.ui.units.LocalUnits
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

// Same comma-vs-dot fix as the fuel sheet ("1850,50" -> 1850.50).
private fun String.toDecimalOrNull(): Double? = replace(',', '.').toDoubleOrNull()

// The date picker speaks "midnight UTC"; our database speaks "local time".
// These two helpers translate between them so the chosen day never shifts by one.
private fun localToPickerMillis(local: Long): Long =
    Instant.ofEpochMilli(local).atZone(ZoneId.systemDefault()).toLocalDate()
        .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun pickerToLocalMillis(picker: Long): Long =
    Instant.ofEpochMilli(picker).atZone(ZoneOffset.UTC).toLocalDate()
        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

private val quickPicks = listOf(
    "Oil Change", "Brake Pads", "Major Service", "Tyre Rotation", "Battery Replacement"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddServiceSheet(
    currentOdometerKm: Int,
    onDismiss: () -> Unit,
    onSave: (title: String, dateMillis: Long, odometerKm: Int, cost: Double, workshop: String, notes: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val units = LocalUnits.current

    // Form state. Text fields hold TEXT; we convert to numbers when validating.
    var title by remember { mutableStateOf("") }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var odometer by remember { mutableStateOf(units.editable(units.distanceValue(currentOdometerKm.toDouble()), 0)) }
    var cost by remember { mutableStateOf("") }
    var workshop by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showPicker by remember { mutableStateOf(false) }

    val odometerValue = odometer.toIntOrNull()
    val costValue = cost.toDecimalOrNull()

    // Cost may be 0 (a warranty job), so unlike fuel we allow >= 0.
    val isValid = title.isNotBlank() &&
            odometerValue != null && odometerValue > 0 &&
            costValue != null && costValue >= 0

    fun hideThen(action: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion { action() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardSurface
    ) {
        // verticalScroll: with 6 fields plus a keyboard, the form can be taller than the screen.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Text("Log service", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(16.dp))

            // Quick-pick chips. Tapping one fills the title; the user can still type their own.
            // FlowRow wraps chips onto a new line when they run out of width.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                quickPicks.forEach { pick ->
                    FilterChip(
                        selected = title == pick,
                        onClick = { title = pick },
                        label = { Text(pick) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("What was done?") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            // Read-only: you can't type a date, only pick one via the calendar icon.
            OutlinedTextField(
                value = Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault()).toLocalDate()
                    .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())),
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

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = odometer,
                    onValueChange = { odometer = it.filter(Char::isDigit) },
                    label = { Text("Odometer (${units.distanceUnit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it },
                    label = { Text("Cost (${units.currencySymbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = workshop,
                onValueChange = { workshop = it },
                label = { Text("Workshop (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))

            Button(
                enabled = isValid,
                onClick = {
                    if (odometerValue != null && costValue != null) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        hideThen {
                            onSave(
                                title.trim(), dateMillis,
                                units.distanceFromInput(odometerValue.toDouble()).roundToInt(),
                                costValue, workshop, notes
                            )
                            onDismiss()
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary, contentColor = Background),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text("Save service", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    // The calendar pop-up. Only exists while showPicker is true.
    if (showPicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = localToPickerMillis(dateMillis))
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { dateMillis = pickerToLocalMillis(it) }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = pickerState)
        }
    }
}