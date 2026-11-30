package com.potplant.garage.ui.renewals

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.potplant.garage.data.local.entity.RenewalType
import com.potplant.garage.domain.model.RenewalItem
import com.potplant.garage.domain.model.RenewalStatus
import com.potplant.garage.ui.common.CountUpText
import com.potplant.garage.ui.common.GarageDatePickerDialog
import com.potplant.garage.ui.common.StaggeredEntrance
import com.potplant.garage.ui.common.formatDate
import com.potplant.garage.ui.theme.*
import kotlin.math.abs

@Composable
fun RenewalsScreen(
    onBack: () -> Unit,
    viewModel: RenewalViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Which renewal is being edited (null = calendar closed).
    var editing by remember { mutableStateOf<RenewalType?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Renewals", style = MaterialTheme.typography.headlineLarge)
        }
        Text(
            "Tap a card to set or change its due date.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 12.dp, bottom = 20.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Cards deal in one after another (our StaggeredEntrance helper from Step 4).
            state.items.forEachIndexed { index, item ->
                StaggeredEntrance(index = index) {
                    RenewalCard(item = item, onClick = { editing = item.type })
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    // The calendar pop-up, shown only while `editing` has a value.
    editing?.let { type ->
        val current = state.items.firstOrNull { it.type == type }
        GarageDatePickerDialog(
            // Start on the existing due date, or today if none is set yet.
            initialMillis = current?.dueDateMillis ?: System.currentTimeMillis(),
            onDismiss = { editing = null },
            onConfirm = { viewModel.setDueDate(type, it) }
        )
    }
}

// ---------------------------------------------------------------------------
// LABELS + COLOURS
// ---------------------------------------------------------------------------

private fun RenewalType.title() = when (this) {
    RenewalType.INSURANCE -> "Insurance Renewal"
    RenewalType.LICENSE -> "Vehicle License"
    RenewalType.ROADWORTHY -> "Roadworthy"
    RenewalType.WARRANTY -> "Warranty"
}

private fun statusColor(status: RenewalStatus): Color = when (status) {
    RenewalStatus.NOT_SET -> TextSecondary
    RenewalStatus.OK -> AccentPrimary       // calm teal
    RenewalStatus.SOON -> WarningAmber      // heads-up
    RenewalStatus.URGENT, RenewalStatus.OVERDUE -> PerformanceRed
}

private fun statusLabel(status: RenewalStatus) = when (status) {
    RenewalStatus.NOT_SET -> "Not set"
    RenewalStatus.OK -> "On track"
    RenewalStatus.SOON -> "Due soon"
    RenewalStatus.URGENT -> "Urgent"
    RenewalStatus.OVERDUE -> "Overdue"
}

// ---------------------------------------------------------------------------
// ONE COUNTDOWN CARD
// ---------------------------------------------------------------------------

@Composable
private fun RenewalCard(item: RenewalItem, onClick: () -> Unit) {
    val days = item.daysRemaining

    // Colour and glow strength ease to new values (e.g. right after you change a date).
    val color by animateColorAsState(statusColor(item.status), tween(600), label = "statusColor")
    val glow by animateFloatAsState(item.urgency, tween(800), label = "glow")

    // A slow "breathing" value that bounces between 55% and 100%, forever.
    // We keep it as a State object (no `by`) and only READ it inside drawBehind below.
    // That way only the glow repaints each frame; the card doesn't re-layout.
    val breathing = rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseValue"
    )
    val shouldPulse = item.status == RenewalStatus.URGENT || item.status == RenewalStatus.OVERDUE

    val shape = RoundedCornerShape(24.dp)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)              // keeps the tap ripple inside the rounded corners
            .clickable(onClick = onClick),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        // The outline brightens as the deadline closes in.
        border = BorderStroke(1.dp, color.copy(alpha = 0.12f + 0.5f * glow))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // THE GLOW: a soft radial light in the top-right corner, fading to nothing.
                // drawBehind paints underneath the card's content.
                .drawBehind {
                    val strength = glow * (if (shouldPulse) breathing.value else 1f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(color.copy(alpha = 0.45f * strength), Color.Transparent),
                            center = Offset(size.width, 0f),
                            radius = size.width * 0.8f
                        )
                    )
                }
                .padding(20.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.type.title(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))

                // The big countdown, shaped by how far away the date is.
                when {
                    days == null -> Text(
                        "Not set",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextSecondary
                    )
                    days == 0L -> Text(
                        "Due today",
                        style = MaterialTheme.typography.headlineMedium,
                        color = color
                    )
                    else -> Row(verticalAlignment = Alignment.Bottom) {
                        // Counts up like an odometer. Overdue shows the absolute number.
                        CountUpText(abs(days).toInt(), "", MaterialTheme.typography.displaySmall, color)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (days < 0) "days overdue" else "days remaining",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = item.dueDateMillis?.let { "Due ${formatDate(it)}" } ?: "Tap to set a due date",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                statusLabel(item.status),
                style = MaterialTheme.typography.labelMedium,
                color = color
            )
        }
    }
}