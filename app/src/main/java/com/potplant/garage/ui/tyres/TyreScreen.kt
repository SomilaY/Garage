package com.potplant.garage.ui.tyres

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.potplant.garage.data.local.entity.TyrePosition
import com.potplant.garage.domain.model.TyreInfo
import com.potplant.garage.domain.model.UnitFormatter
import com.potplant.garage.ui.common.CountUpText
import com.potplant.garage.ui.common.formatDate
import com.potplant.garage.ui.theme.*
import com.potplant.garage.ui.units.LocalUnits

// Which pop-up (if any) is open. A "sealed interface" is a closed list of
// possibilities, like a menu: exactly one of these, or none.
private sealed interface TyreDialog {
    object Pressures : TyreDialog
    data class Reading(val position: TyrePosition) : TyreDialog
    data class Replace(val position: TyrePosition) : TyreDialog
}

@Composable
fun TyreScreen(
    onBack: () -> Unit,
    viewModel: TyreViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    var selected by remember { mutableStateOf<TyrePosition?>(null) } // the wheel the user tapped
    var dialog by remember { mutableStateOf<TyreDialog?>(null) }

    // Look up one wheel's data by position (null if not loaded yet).
    fun tyre(position: TyrePosition) = state.tyres.firstOrNull { it.position == position }

    // Tapping a wheel selects it; tapping it again deselects.
    fun onWheelTap(position: TyrePosition) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        selected = if (selected == position) null else position
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // ---------- Header ----------
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Tyres", style = MaterialTheme.typography.headlineLarge)
        }
        Row(
            modifier = Modifier.padding(start = 12.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // When a reading changes, this number rolls to the new value.
            CountUpText(state.overallHealthPercent, "%", MaterialTheme.typography.headlineMedium, AccentPrimary)
            Spacer(Modifier.width(8.dp))
            Text(
                "overall health",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        Spacer(Modifier.height(16.dp))

        // ---------- Car + four gauges ----------
        // The car is drawn in the MIDDLE; a gauge sits beside each wheel.
        Box(modifier = Modifier.fillMaxWidth().height(420.dp)) {
            CarTopView(
                frontLeft = wheelColor(tyre(TyrePosition.FRONT_LEFT)),
                frontRight = wheelColor(tyre(TyrePosition.FRONT_RIGHT)),
                rearLeft = wheelColor(tyre(TyrePosition.REAR_LEFT)),
                rearRight = wheelColor(tyre(TyrePosition.REAR_RIGHT)),
                modifier = Modifier.align(Alignment.Center).width(116.dp).fillMaxHeight()
            )

            // offset() nudges each gauge down/up so it lines up with its axle.
            WheelGauge(
                position = TyrePosition.FRONT_LEFT, tyre = tyre(TyrePosition.FRONT_LEFT),
                isSelected = selected == TyrePosition.FRONT_LEFT,
                onClick = { onWheelTap(TyrePosition.FRONT_LEFT) },
                modifier = Modifier.align(Alignment.TopStart).offset(y = 40.dp)
            )
            WheelGauge(
                position = TyrePosition.FRONT_RIGHT, tyre = tyre(TyrePosition.FRONT_RIGHT),
                isSelected = selected == TyrePosition.FRONT_RIGHT,
                onClick = { onWheelTap(TyrePosition.FRONT_RIGHT) },
                modifier = Modifier.align(Alignment.TopEnd).offset(y = 40.dp)
            )
            WheelGauge(
                position = TyrePosition.REAR_LEFT, tyre = tyre(TyrePosition.REAR_LEFT),
                isSelected = selected == TyrePosition.REAR_LEFT,
                onClick = { onWheelTap(TyrePosition.REAR_LEFT) },
                modifier = Modifier.align(Alignment.BottomStart).offset(y = (-40).dp)
            )
            WheelGauge(
                position = TyrePosition.REAR_RIGHT, tyre = tyre(TyrePosition.REAR_RIGHT),
                isSelected = selected == TyrePosition.REAR_RIGHT,
                onClick = { onWheelTap(TyrePosition.REAR_RIGHT) },
                modifier = Modifier.align(Alignment.BottomEnd).offset(y = (-40).dp)
            )
        }

        Spacer(Modifier.height(16.dp))

        // ---------- Actions for the whole car ----------
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.rotate() // the rings glide to their new positions
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).height(52.dp)
            ) { Text("Rotate tyres") }

            Button(
                onClick = { dialog = TyreDialog.Pressures },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary, contentColor = Background),
                modifier = Modifier.weight(1f).height(52.dp)
            ) { Text("Log pressures") }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- Details panel ----------
        // AnimatedContent cross-fades between "hint" and "details" (and between
        // different wheels) instead of snapping.
        AnimatedContent(
            targetState = selected,
            transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
            label = "details"
        ) { position ->
            val picked = position?.let { tyre(it) }
            if (picked == null) {
                Text(
                    "Tap a tyre to see its details.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
            } else {
                TyreDetails(
                    tyre = picked,
                    onUpdate = { dialog = TyreDialog.Reading(picked.position) },
                    onReplace = { dialog = TyreDialog.Replace(picked.position) }
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    // ---------- Pop-ups ----------
    // `when` picks the right dialog for the current state; null shows nothing.
    when (val d = dialog) {
        TyreDialog.Pressures -> LogPressuresDialog(
            tyres = state.tyres,
            onDismiss = { dialog = null },
            onSave = viewModel::logPressures
        )
        is TyreDialog.Reading -> tyre(d.position)?.let { t ->
            UpdateReadingDialog(
                tyre = t,
                onDismiss = { dialog = null },
                onSave = { tread, psi -> viewModel.updateReading(d.position, tread, psi) }
            )
        }
        is TyreDialog.Replace -> tyre(d.position)?.let { t ->
            ReplaceDialog(
                tyre = t,
                onDismiss = { dialog = null },
                onConfirm = { brand ->
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.replace(d.position, brand)
                }
            )
        }
        null -> Unit
    }
}

// ---------------------------------------------------------------------------
// COLOURS + LABELS
// ---------------------------------------------------------------------------

// Traffic-light colouring: healthy, wearing, replace soon.
private fun wheelColor(tyre: TyreInfo?): Color = when {
    tyre == null -> TextSecondary
    tyre.health >= 0.6f -> SuccessGreen
    tyre.health >= 0.3f -> WarningAmber
    else -> PerformanceRed
}

private fun statusText(tyre: TyreInfo): String = when {
    tyre.health >= 0.6f -> "Good condition"
    tyre.health >= 0.3f -> "Wearing"
    else -> "Replace soon"
}

private fun TyrePosition.label() = when (this) {
    TyrePosition.FRONT_LEFT -> "Front Left"
    TyrePosition.FRONT_RIGHT -> "Front Right"
    TyrePosition.REAR_LEFT -> "Rear Left"
    TyrePosition.REAR_RIGHT -> "Rear Right"
}

private fun TyrePosition.shortLabel() = when (this) {
    TyrePosition.FRONT_LEFT -> "FL"
    TyrePosition.FRONT_RIGHT -> "FR"
    TyrePosition.REAR_LEFT -> "RL"
    TyrePosition.REAR_RIGHT -> "RR"
}

// 32.0 -> "32", 32.5 -> "32.5" (so text fields don't show "32.0").
private fun Double.clean(): String = if (this % 1.0 == 0.0) toInt().toString() else toString()

// ---------------------------------------------------------------------------
// THE CAR (drawn by hand on a Canvas)
// ---------------------------------------------------------------------------

// A Canvas is a blank sheet you draw on with coordinates. Instead of fixed pixel
// numbers we use FRACTIONS of the width (w) and height (h): "0.5f * w" is "halfway across".
// That way the drawing scales to any screen, like a vector sketch.
@Composable
private fun CarTopView(
    frontLeft: Color, frontRight: Color, rearLeft: Color, rearRight: Color,
    modifier: Modifier = Modifier
) {
    // Wheel colours fade smoothly when health changes (e.g. after replacing a tyre).
    val fl by animateColorAsState(frontLeft, tween(600), label = "fl")
    val fr by animateColorAsState(frontRight, tween(600), label = "fr")
    val rl by animateColorAsState(rearLeft, tween(600), label = "rl")
    val rr by animateColorAsState(rearRight, tween(600), label = "rr")

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val wheelSize = Size(w * 0.2f, h * 0.17f)
        val wheelCorner = CornerRadius(8.dp.toPx())

        // 1) WHEELS FIRST, so the body is painted over their inner edge (like wheel arches).
        drawRoundRect(fl, Offset(w * 0.02f, h * 0.14f), wheelSize, wheelCorner)
        drawRoundRect(fr, Offset(w * 0.78f, h * 0.14f), wheelSize, wheelCorner)
        drawRoundRect(rl, Offset(w * 0.02f, h * 0.69f), wheelSize, wheelCorner)
        drawRoundRect(rr, Offset(w * 0.78f, h * 0.69f), wheelSize, wheelCorner)

        // 2) BODY: a tall rounded shape with a subtle top-to-bottom gradient ("metal" sheen).
        val bodyTopLeft = Offset(w * 0.13f, h * 0.02f)
        val bodySize = Size(w * 0.74f, h * 0.96f)
        val bodyCorner = CornerRadius(w * 0.3f)
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF2A333E), Color(0xFF1B222A))),
            topLeft = bodyTopLeft, size = bodySize, cornerRadius = bodyCorner
        )
        // Thin light outline for the "carved glass" edge.
        drawRoundRect(
            color = Color.White.copy(alpha = 0.12f),
            topLeft = bodyTopLeft, size = bodySize, cornerRadius = bodyCorner,
            style = Stroke(width = 1.dp.toPx())
        )

        // 3) GLASS: windscreen, roof, rear window.
        val glass = Color(0xFF0E1216)
        drawRoundRect(glass, Offset(w * 0.22f, h * 0.29f), Size(w * 0.56f, h * 0.13f), CornerRadius(w * 0.08f))
        drawRoundRect(Color(0xFF232B35), Offset(w * 0.22f, h * 0.43f), Size(w * 0.56f, h * 0.17f), CornerRadius(w * 0.06f))
        drawRoundRect(glass, Offset(w * 0.24f, h * 0.61f), Size(w * 0.52f, h * 0.09f), CornerRadius(w * 0.08f))

        // 4) LIGHTS: teal headlights at the front, red tail-lights at the back.
        val lightCorner = CornerRadius(4.dp.toPx())
        val lightSize = Size(w * 0.16f, h * 0.014f)
        drawRoundRect(AccentSecondary, Offset(w * 0.2f, h * 0.045f), lightSize, lightCorner)
        drawRoundRect(AccentSecondary, Offset(w * 0.64f, h * 0.045f), lightSize, lightCorner)
        drawRoundRect(PerformanceRed, Offset(w * 0.2f, h * 0.94f), lightSize, lightCorner)
        drawRoundRect(PerformanceRed, Offset(w * 0.64f, h * 0.94f), lightSize, lightCorner)
    }
}

// ---------------------------------------------------------------------------
// ONE WHEEL GAUGE (ring + percentage + label)
// ---------------------------------------------------------------------------

@Composable
private fun WheelGauge(
    position: TyrePosition,
    tyre: TyreInfo?,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val units = LocalUnits.current
    val health = tyre?.health ?: 0f
    val color = wheelColor(tyre)

    // These "animate...AsState" calls are the secret to everything feeling smooth:
    // give them a new target and they glide there instead of jumping.
    val progress by animateFloatAsState(health, tween(900), label = "ring")
    val ringColor by animateColorAsState(color, tween(600), label = "ringColor")
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy), // a little springy "pop"
        label = "scale"
    )
    val background by animateColorAsState(
        if (isSelected) CardSurface else Color.Transparent, label = "bg"
    )
    val borderColor by animateColorAsState(
        if (isSelected) AccentPrimary.copy(alpha = 0.6f) else Color.Transparent, label = "border"
    )

    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .width(96.dp)
            .scale(scale)
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(68.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 7.dp.toPx()
                val inset = stroke / 2 // keeps the thick line inside the box instead of clipped
                val arcSize = Size(size.width - stroke, size.height - stroke)

                // The faint full circle underneath (the "track")...
                drawArc(
                    color = Color.White.copy(alpha = 0.08f),
                    startAngle = -90f, sweepAngle = 360f, useCenter = false,
                    topLeft = Offset(inset, inset), size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                // ...and the coloured arc on top. -90° = start at 12 o'clock.
                // Sweep = how much of the 360° circle to fill.
                drawArc(
                    color = ringColor,
                    startAngle = -90f, sweepAngle = 360f * progress, useCenter = false,
                    topLeft = Offset(inset, inset), size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.titleSmall
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(position.label(), style = MaterialTheme.typography.labelMedium)
        Text(
            text = tyre?.let { units.pressure(it.pressurePsi) } ?: "—",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ---------------------------------------------------------------------------
// DETAILS PANEL
// ---------------------------------------------------------------------------

@Composable
private fun TyreDetails(tyre: TyreInfo, onUpdate: () -> Unit, onReplace: () -> Unit) {
    val units = LocalUnits.current
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tyre.position.label(), style = MaterialTheme.typography.titleLarge)
                Text(statusText(tyre), style = MaterialTheme.typography.labelLarge, color = wheelColor(tyre))
            }
            Spacer(Modifier.height(12.dp))
            DetailRow("Brand", tyre.brand.ifBlank { "—" })
            DetailRow("Tread depth", "${tyre.treadDepthMm.clean()} mm")
            DetailRow("Pressure", units.pressure(tyre.pressurePsi))
            DetailRow("Fitted", formatDate(tyre.fittedDateMillis))
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onUpdate, modifier = Modifier.weight(1f)) { Text("Update reading") }
                OutlinedButton(onClick = onReplace, modifier = Modifier.weight(1f)) { Text("Replace") }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value)
    }
}

// ---------------------------------------------------------------------------
// DIALOGS
// ---------------------------------------------------------------------------

// Accepts "32", "32.5" or "32,5"; rejects anything that isn't a believable tyre pressure.
private fun String.toPsiOrNull(units: UnitFormatter): Double? =
    replace(',', '.').toDoubleOrNull()
        ?.let { units.pressureFromInput(it) }
        ?.takeIf { it in 5.0..80.0 }

// Same idea for tread depth in millimetres.
private fun String.toTreadOrNull(): Double? =
    replace(',', '.').toDoubleOrNull()?.takeIf { it in 0.0..12.0 }

@Composable
private fun LogPressuresDialog(
    tyres: List<TyreInfo>,
    onDismiss: () -> Unit,
    onSave: (Map<TyrePosition, Double>) -> Unit
) {
    val units = LocalUnits.current
    // Values shown in the user's pressure unit. Existing values are preserved if untouched.
    val startTexts = remember(tyres, units.settings) {
        tyres.associate { it.position to units.editable(units.pressureValue(it.pressurePsi), 1) }
    }
    val fields = remember(startTexts) {
        mutableStateMapOf<TyrePosition, String>().apply {
            startTexts.forEach { (position, text) -> put(position, text) }
        }
    }
    val parsed = TyrePosition.entries.associateWith { position ->
        val text = fields[position] ?: ""
        if (text == startTexts[position]) {
            tyres.firstOrNull { it.position == position }?.pressurePsi
        } else {
            text.toPsiOrNull(units)
        }
    }
    val allValid = parsed.values.all { it != null }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log pressures") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Enter each tyre’s pressure in ${units.pressureUnit}.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                // chunked(2) turns [FL, FR, RL, RR] into [[FL, FR], [RL, RR]] = two rows of two.
                TyrePosition.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { position ->
                            OutlinedTextField(
                                value = fields[position] ?: "",
                                onValueChange = { fields[position] = it },
                                label = { Text(position.shortLabel()) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = allValid,
                onClick = {
                    onSave(parsed.mapValues { it.value!! }) // safe: allValid guarantees no nulls
                    onDismiss()
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun UpdateReadingDialog(
    tyre: TyreInfo,
    onDismiss: () -> Unit,
    onSave: (treadMm: Double, psi: Double) -> Unit
) {
    val units = LocalUnits.current
    val shownPsi = units.editable(units.pressureValue(tyre.pressurePsi), 1)
    var tread by remember(tyre) { mutableStateOf(tyre.treadDepthMm.clean()) }
    var psi by remember(tyre, units.settings) { mutableStateOf(shownPsi) }
    val treadValue = tread.toTreadOrNull()
    val psiValue = if (psi == shownPsi) tyre.pressurePsi else psi.toPsiOrNull(units)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${tyre.position.label()} reading") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = tread, onValueChange = { tread = it },
                    label = { Text("Tread depth (mm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = psi, onValueChange = { psi = it },
                    label = { Text("Pressure (${units.pressureUnit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = treadValue != null && psiValue != null,
                onClick = {
                    if (treadValue != null && psiValue != null) onSave(treadValue, psiValue)
                    onDismiss()
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ReplaceDialog(
    tyre: TyreInfo,
    onDismiss: () -> Unit,
    onConfirm: (brand: String) -> Unit
) {
    var brand by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Replace ${tyre.position.label()}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "This fits a brand-new tyre: full tread, fitted today.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = brand, onValueChange = { brand = it },
                    label = { Text("Brand (optional)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(brand); onDismiss() }) { Text("Fit new tyre") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}