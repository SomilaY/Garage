package com.potplant.garage.ui.service

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.potplant.garage.domain.model.ServiceItem
import com.potplant.garage.ui.common.CountUpDecimal
import com.potplant.garage.ui.common.CountUpText
import com.potplant.garage.ui.components.DashboardCard
import com.potplant.garage.ui.theme.AccentPrimary
import com.potplant.garage.ui.theme.Background
import com.potplant.garage.ui.theme.CardSurface
import com.potplant.garage.ui.theme.PerformanceRed
import com.potplant.garage.ui.theme.TextSecondary
import com.potplant.garage.ui.units.LocalUnits
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ServiceScreen(viewModel: ServiceViewModel = hiltViewModel()) {
    val units = LocalUnits.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    var showSheet by remember { mutableStateOf(false) }

    // ONE id for the whole screen = a true accordion: opening a card closes the others.
    // (If each card kept its own open/closed flag, several could be open at once.)
    var expandedId by remember { mutableStateOf<Long?>(null) }

    // Which job the user is about to delete (null = no dialog showing).
    var pendingDelete by remember { mutableStateOf<ServiceItem?>(null) }

    // Sort jobs into month buckets, e.g. {Nov 2026: [...], Aug 2026: [...]}.
    // groupBy keeps the order, so the newest month stays first.
    // remember(...) = only redo this when the list actually changes.
    val grouped = remember(state.items) {
        state.items.groupBy {
            YearMonth.from(Instant.ofEpochMilli(it.dateMillis).atZone(ZoneId.systemDefault()))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(top = 24.dp, bottom = 110.dp)) {

            // ---------- Title + summary ----------
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        "Service",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DashboardCard("Total Spent", modifier = Modifier.weight(1f)) {
                            CountUpDecimal(
                                state.totalSpent.toFloat(),
                                MaterialTheme.typography.headlineSmall,
                                prefix = units.currencySymbol, decimals = 0
                            )
                        }
                        DashboardCard("Jobs Logged", modifier = Modifier.weight(1f)) {
                            CountUpText(
                                state.items.size, "",
                                MaterialTheme.typography.headlineSmall,
                                AccentPrimary
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }

            // ---------- Empty state ----------
            if (state.items.isEmpty()) {
                item {
                    Text(
                        "No service history yet.\nTap “Log service” to add your first record.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }

            // ---------- The timeline ----------
            grouped.forEach { (month, jobs) ->
                // stickyHeader: this row sticks to the top while its month's jobs scroll under it.
                stickyHeader(key = "header-$month") { MonthHeader(month) }

                items(jobs, key = { it.id }) { job ->
                    TimelineItem(
                        item = job,
                        expanded = expandedId == job.id,
                        isLast = job.id == jobs.last().id && month == grouped.keys.last(),
                        onToggle = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) // light tick
                            // Tap the open card -> close it. Tap another -> switch to it.
                            expandedId = if (expandedId == job.id) null else job.id
                        },
                        onDelete = { pendingDelete = job },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showSheet = true },
            containerColor = AccentPrimary,
            contentColor = Background,
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Log service") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        )
    }

    if (showSheet) {
        AddServiceSheet(
            currentOdometerKm = state.currentOdometerKm,
            onDismiss = { showSheet = false },
            onSave = viewModel::addRecord
        )
    }

    // Confirm before deleting. A mis-tap shouldn't wipe a record for good.
    pendingDelete?.let { job ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete record?") },
            text = { Text("“${job.title}” will be removed from your service history.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(job.id)
                    expandedId = null
                    pendingDelete = null
                }) { Text("Delete", color = PerformanceRed) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
}

// The sticky "NOVEMBER 2026" label.
// It needs a SOLID background, otherwise cards would show through it while scrolling underneath.
@Composable
private fun MonthHeader(month: YearMonth) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Background)
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text(
            text = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())).uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = AccentPrimary
        )
    }
}

// One row of the timeline: [rail with dot]  [expandable card].
@Composable
private fun TimelineItem(
    item: ServiceItem,
    expanded: Boolean,
    isLast: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val units = LocalUnits.current

    // The arrow spins smoothly between pointing down (0°) and up (180°).
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")

    // The dot glows teal on the open card, grey otherwise.
    val dotColor = if (expanded) AccentPrimary else TextSecondary
    val railColor = AccentPrimary.copy(alpha = 0.25f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            // drawBehind = paint on the Canvas BEHIND this row's content.
            // The row's height follows the card, so as the card expands, the line grows with it.
            .drawBehind {
                val railX = 16.dp.toPx()      // centre of the 32dp-wide rail
                val dotY = 30.dp.toPx()       // dot sits level with the card's title
                val lineEnd = if (isLast) dotY else size.height // last item: the line stops at its dot
                drawLine(railColor, Offset(railX, 0f), Offset(railX, lineEnd), strokeWidth = 2.dp.toPx())
                drawCircle(dotColor.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = Offset(railX, dotY)) // soft halo
                drawCircle(dotColor, radius = 5.dp.toPx(), center = Offset(railX, dotY))                     // solid dot
            }
    ) {
        Spacer(Modifier.width(32.dp)) // the rail's lane; the card sits to its right

        Card(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 12.dp), // the gap between cards (inside the row, so the rail stays unbroken)
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface)
        ) {
            Column(
                modifier = Modifier
                    .clickable(onClick = onToggle)
                    .padding(18.dp)
            ) {
                // ----- Always visible: the "folder tab" -----
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            formatDate(item.dateMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(units.money(item.cost), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = TextSecondary,
                        modifier = Modifier.rotate(rotation)
                    )
                }

                // ----- Only when expanded: the folder's contents -----
                // A gentle spring on the way in; a quick fold on the way out.
                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow)) + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.padding(top = 14.dp)) {
                        DetailLine("Mileage", units.distance(item.odometerKm.toDouble()))
                        DetailLine("Workshop", item.workshop.ifBlank { "—" })

                        if (item.notes.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                item.notes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onDelete) {
                                Icon(Icons.Filled.Delete, contentDescription = null, tint = PerformanceRed)
                                Spacer(Modifier.width(6.dp))
                                Text("Delete", color = PerformanceRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

// A "label ........ value" pair inside the expanded card.
@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun formatDate(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
        .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))