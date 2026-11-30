package com.potplant.garage.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.potplant.garage.domain.model.Car
import com.potplant.garage.domain.model.CarDraft
import com.potplant.garage.domain.model.UnitFormatter
import com.potplant.garage.ui.common.GarageDatePickerDialog
import com.potplant.garage.ui.common.formatDate
import com.potplant.garage.ui.theme.AccentPrimary
import com.potplant.garage.ui.theme.Background
import com.potplant.garage.ui.units.UnitsPicker
import com.potplant.garage.ui.units.UnitsViewModel
import com.potplant.garage.ui.units.LocalUnits
import java.time.LocalDate
import kotlin.math.roundToInt

// Accepts "950000" or "950000,50" (comma decimals are common here).
private fun String.toDecimalOrNull(): Double? = replace(',', '.').toDoubleOrNull()

// 60.0 -> "60", 60.5 -> "60.5" (so edit fields don't show "60.0").
private fun Double.clean(): String = if (this % 1.0 == 0.0) toInt().toString() else toString()

// ---------------------------------------------------------------------------
// The edit screen's "wrapper": waits for the car to load, then shows the form pre-filled.
// ---------------------------------------------------------------------------
@Composable
fun EditCarRoute(
    onDone: () -> Unit,
    viewModel: CarFormViewModel = hiltViewModel()
) {
    val car by viewModel.car.collectAsStateWithLifecycle()

    // `car?.let` = "only once the car has loaded". The form copies its starting values
    // only the first time it appears, so it must not be shown before the data exists.
    car?.let { current ->
        CarFormScreen(
            title = "Edit vehicle",
            subtitle = null,
            initial = current,
            submitLabel = "Save changes",
            onBack = onDone,
            onSubmit = { draft ->
                viewModel.save(draft)
                onDone()
            }
        )
    }
}

// ---------------------------------------------------------------------------
// THE FORM
// ---------------------------------------------------------------------------
@Composable
fun CarFormScreen(
    title: String,
    subtitle: String?,
    initial: Car?,                   // null = brand-new car, non-null = editing this one
    submitLabel: String,
    onSubmit: (CarDraft) -> Unit,
    onBack: (() -> Unit)? = null     // no back arrow during onboarding: there's nowhere to go back to
) {
    val haptics = LocalHapticFeedback.current
    val units = LocalUnits.current

    // ---------- Form state ----------
    // Every field starts from the existing car (edit) or from blank/sensible defaults (new).
    // Fields hold TEXT; we convert to numbers when validating (same approach as the fuel sheet).
    var year by remember { mutableStateOf(initial?.year?.toString() ?: "") }
    var make by remember { mutableStateOf(initial?.make ?: "") }
    var model by remember { mutableStateOf(initial?.model ?: "") }
    var vin by remember { mutableStateOf(initial?.vin ?: "") }
    var registration by remember { mutableStateOf(initial?.registration ?: "") }
    var purchaseDate by remember { mutableLongStateOf(initial?.purchaseDateMillis ?: System.currentTimeMillis()) }
    var price by remember { mutableStateOf(initial?.purchasePrice?.clean() ?: "") }
    val shownPurchaseOdo = initial?.let { units.editable(units.distanceValue(it.purchaseOdometerKm.toDouble()), 0) }
    val shownCurrentOdo = initial?.let { units.editable(units.distanceValue(it.currentOdometerKm.toDouble()), 0) }
    val shownTank = initial?.let { units.editable(units.volumeValue(it.fuelTankLitres), 1) }
    val shownInterval = initial?.let { units.editable(units.distanceValue(it.serviceIntervalKm.toDouble()), 0) }

    var purchaseOdo by remember(initial?.purchaseOdometerKm, units.settings.system) {
        mutableStateOf(shownPurchaseOdo ?: "")
    }
    var currentOdo by remember(initial?.currentOdometerKm, units.settings.system) {
        mutableStateOf(shownCurrentOdo ?: "")
    }
    var tank by remember(initial?.fuelTankLitres, units.settings.system) {
        mutableStateOf(shownTank ?: units.editable(units.volumeValue(60.0), 1))
    }
    var intervalKm by remember(initial?.serviceIntervalKm, units.settings.system) {
        mutableStateOf(shownInterval ?: units.defaultServiceInterval.toString())
    }
    var intervalMonths by remember { mutableStateOf(initial?.serviceIntervalMonths?.toString() ?: "12") }
    var showPicker by remember { mutableStateOf(false) }

    // ---------- Validation ----------
    // Each value is either a valid number or null. `takeIf` keeps a value only if it's believable.
    val thisYear = LocalDate.now().year
    val yearValue = year.toIntOrNull()?.takeIf { it in 1950..(thisYear + 1) }
    val priceValue = price.toDecimalOrNull()?.takeIf { it >= 0.0 }
    // Convert edited text back to canonical km and litres. Untouched values retain their exact stored form.
    val purchaseOdoValue = toKm(purchaseOdo, shownPurchaseOdo, initial?.purchaseOdometerKm, units)
    val currentOdoValue = toKm(currentOdo, shownCurrentOdo, initial?.currentOdometerKm, units)
    val tankValue = tank.toDecimalOrNull()?.let { typed ->
        if (initial != null && tank == shownTank) initial.fuelTankLitres else units.volumeFromInput(typed)
    }?.takeIf { it in 10.0..200.0 }
    val kmValue = toKm(intervalKm, shownInterval, initial?.serviceIntervalKm, units)
        ?.takeIf { it in 1_000..50_000 }
    val monthsValue = intervalMonths.toIntOrNull()?.takeIf { it in 1..36 }

    // The car can't have driven backwards since you bought it.
    val odometerOrderOk = purchaseOdoValue != null && currentOdoValue != null &&
            currentOdoValue >= purchaseOdoValue

    // The finished draft exists ONLY if everything is valid. The button watches this.
    val draft: CarDraft? =
        if (yearValue != null && make.isNotBlank() && model.isNotBlank() && priceValue != null &&
            purchaseOdoValue != null && currentOdoValue != null && odometerOrderOk &&
            tankValue != null && kmValue != null && monthsValue != null
        ) {
            CarDraft(
                year = yearValue, make = make, model = model,
                vin = vin, registration = registration,
                purchaseDateMillis = purchaseDate, purchasePrice = priceValue,
                purchaseOdometerKm = purchaseOdoValue, currentOdometerKm = currentOdoValue,
                fuelTankLitres = tankValue,
                serviceIntervalKm = kmValue, serviceIntervalMonths = monthsValue
            )
        } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()       // keep clear of the clock/battery icons
            .imePadding()              // and lift above the keyboard
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        }
        Text(title, style = MaterialTheme.typography.headlineLarge)
        subtitle?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (initial == null) {
            val unitsViewModel: UnitsViewModel = hiltViewModel()
            val unitSettings by unitsViewModel.settings.collectAsStateWithLifecycle()
            FormSection("Units & currency") {
                UnitsPicker(
                    settings = unitSettings,
                    onSystemChange = unitsViewModel::setSystem,
                    onCurrencyChange = unitsViewModel::setCurrency
                )
            }
        }
        Spacer(Modifier.height(24.dp))

        FormSection("The car") {
            FormField("Year", year, { year = it }, KeyboardType.Number, digitsOnly = true)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FormField("Make", make, { make = it }, modifier = Modifier.weight(1f))
                FormField("Model", model, { model = it }, modifier = Modifier.weight(1f))
            }
            // VIN: letters and digits only, always capitals, max 17 characters (the real VIN length).
            FormField("VIN (optional)", vin, { vin = it.uppercase().filter(Char::isLetterOrDigit).take(17) })
            FormField("Registration (optional)", registration, { registration = it.uppercase() })
        }

        FormSection("Purchase") {
            // Read-only: you can't type a date, only pick one with the calendar icon.
            OutlinedTextField(
                value = formatDate(purchaseDate),
                onValueChange = {},
                readOnly = true,
                label = { Text("Purchase date") },
                trailingIcon = {
                    IconButton(onClick = { showPicker = true }) {
                        Icon(Icons.Filled.DateRange, contentDescription = "Pick date")
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            FormField("Purchase price", price, { price = it }, KeyboardType.Decimal, prefix = "${units.currencySymbol} ")
            FormField("Odometer at purchase", purchaseOdo, { purchaseOdo = it }, KeyboardType.Number,
                digitsOnly = true, suffix = " ${units.distanceUnit}")
        }

        FormSection("Right now") {
            FormField(
                "Current odometer", currentOdo, { currentOdo = it }, KeyboardType.Number,
                digitsOnly = true, suffix = " ${units.distanceUnit}",
                // A gentle, specific message instead of a silently greyed-out button.
                errorText = if (purchaseOdoValue != null && currentOdoValue != null && !odometerOrderOk)
                    "Can't be lower than the odometer at purchase" else null
            )
            FormField("Fuel tank size", tank, { tank = it }, KeyboardType.Decimal, suffix = " ${units.volumeUnit}")
        }

        FormSection("Service plan") {
            Text(
                "Used to work out when your next service is due.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FormField("Every", intervalKm, { intervalKm = it }, KeyboardType.Number,
                    digitsOnly = true, suffix = " ${units.distanceUnit}", modifier = Modifier.weight(1f))
                FormField("or every", intervalMonths, { intervalMonths = it }, KeyboardType.Number,
                    digitsOnly = true, suffix = " mo", modifier = Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(8.dp))
        Button(
            enabled = draft != null,   // greys out until every field is valid
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                draft?.let(onSubmit)
            },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary, contentColor = Background),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text(submitLabel, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(32.dp))
    }

    if (showPicker) {
        GarageDatePickerDialog(
            initialMillis = purchaseDate,
            onDismiss = { showPicker = false },
            onConfirm = { purchaseDate = it }
        )
    }
}

// Typed text -> km. Untouched existing values retain their exact stored reading.
private fun toKm(text: String, shownAtStart: String?, storedAtStart: Int?, units: UnitFormatter): Int? =
    if (shownAtStart != null && text == shownAtStart && storedAtStart != null) storedAtStart
    else text.toIntOrNull()?.let { units.distanceFromInput(it.toDouble()).roundToInt() }

// A titled group of fields.
@Composable
private fun FormSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
    Spacer(Modifier.height(28.dp))
}

// One text field, styled the same everywhere. `digitsOnly` quietly drops any non-digit typed.
@Composable
private fun FormField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    keyboard: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier.fillMaxWidth(),
    digitsOnly: Boolean = false,
    prefix: String? = null,
    suffix: String? = null,
    errorText: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(if (digitsOnly) it.filter(Char::isDigit) else it) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboard,
            // Text fields (make, model...) start each word with a capital letter.
            capitalization = if (keyboard == KeyboardType.Text) KeyboardCapitalization.Words
            else KeyboardCapitalization.None
        ),
        prefix = if (prefix != null) { { Text(prefix) } } else null,
        suffix = if (suffix != null) { { Text(suffix) } } else null,
        isError = errorText != null,
        supportingText = if (errorText != null) { { Text(errorText) } } else null,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    )
}