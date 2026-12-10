package com.potplant.garage.ui.stats

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.potplant.garage.domain.model.MonthPoint
import com.potplant.garage.domain.model.UnitFormatter
import com.potplant.garage.ui.common.CountUpDecimal
import com.potplant.garage.ui.components.DashboardCard
import com.potplant.garage.ui.theme.*
import com.potplant.garage.ui.units.LocalUnits
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

// Each chart metric converts and prints its values in the user's selected units.
private enum class FuelMetric {
    SPEND, ECONOMY, COST_PER_DISTANCE;

    fun label(units: UnitFormatter) = when (this) {
        SPEND -> "Spend"
        ECONOMY -> "Economy"
        COST_PER_DISTANCE -> "Cost / ${units.distanceUnit}"
    }

    // Convert stored km / litres-per-100km values before plotting.
    fun shown(units: UnitFormatter, stored: Float): Float = when (this) {
        SPEND -> stored
        ECONOMY -> units.economyValue(stored.toDouble()).toFloat()
        COST_PER_DISTANCE -> units.costPerDistanceValue(stored.toDouble()).toFloat()
    }

    fun prefix(units: UnitFormatter) = if (this == ECONOMY) "" else units.currencySymbol

    fun suffix(units: UnitFormatter) = when (this) {
        SPEND -> ""
        ECONOMY -> " ${units.economyUnit}"
        COST_PER_DISTANCE -> "/${units.distanceUnit}"
    }

    val decimals: Int
        get() = when (this) {
            SPEND -> 0
            ECONOMY -> 1
            COST_PER_DISTANCE -> 2
        }

    // The number has already been converted to the display unit.
    fun format(units: UnitFormatter, shown: Float) =
        prefix(units) + "%.${decimals}f".format(shown) + suffix(units)

    // More spend or more fuel per distance is bad; more mpg is good.
    fun higherIsBetter(units: UnitFormatter) = this == ECONOMY && !units.lowerEconomyIsBetter
}

@Composable
fun StatsScreen(viewModel: StatsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val analytics = state.analytics
    val units = LocalUnits.current

    var metric by remember { mutableStateOf(FuelMetric.SPEND) }

    val series: List<MonthPoint> = when (metric) {
        FuelMetric.SPEND -> analytics.spend
        FuelMetric.ECONOMY -> analytics.economy
        FuelMetric.COST_PER_DISTANCE -> analytics.costPerKm
    }
    val accent = when (metric) {
        FuelMetric.SPEND -> ElectricBlue
        FuelMetric.ECONOMY -> AccentPrimary
        FuelMetric.COST_PER_DISTANCE -> AccentSecondary
    }

    // The chart gets converted values, so the mpg line rises as efficiency improves.
    val chartPoints = remember(series, metric, units) {
        val short = DateTimeFormatter.ofPattern("MMM", Locale.getDefault())
        val full = DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())
        series.map {
            ChartPoint(it.month.format(short), it.month.format(full), metric.shown(units, it.value))
        }
    }

    val latest = chartPoints.lastOrNull()
    val previous = chartPoints.getOrNull(chartPoints.size - 2)
    val changePercent = if (latest != null && previous != null && previous.value != 0f)
        (latest.value - previous.value) / previous.value * 100f else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Text("Statistics", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(20.dp))
        Text("Fuel analytics", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FuelMetric.entries.forEach { option ->
                FilterChip(
                    selected = metric == option,
                    onClick = { metric = option },
                    label = { Text(option.label(units)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AccentPrimary.copy(alpha = 0.18f),
                        selectedLabelColor = AccentSecondary,
                        containerColor = CardSurface,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = metric == option,
                        borderColor = TextSecondary.copy(alpha = 0.35f),
                        selectedBorderColor = AccentPrimary.copy(alpha = 0.65f)
                    )
                )
            }
        }
        Spacer(Modifier.height(20.dp))

        if (latest == null) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (metric == FuelMetric.SPEND)
                        "Log a few fill-ups on the Fuel tab and your spending trend will appear here."
                    else
                        "Economy needs at least two full-tank fill-ups. Log another one and the curve will appear.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp)
                )
            }
        } else {
            key(metric, units) {
                CountUpDecimal(
                    target = latest.value,
                    style = MaterialTheme.typography.displaySmall,
                    prefix = metric.prefix(units),
                    suffix = metric.suffix(units),
                    decimals = metric.decimals,
                    color = accent
                )
            }
            Row {
                Text(
                    "Latest month · ${latest.fullLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                changePercent?.let { change ->
                    Spacer(Modifier.width(10.dp))
                    val isWorse = if (metric.higherIsBetter(units)) change < 0f else change > 0f
                    Text(
                        text = (if (change >= 0) "▲ " else "▼ ") + "%.1f%%".format(abs(change)),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isWorse) PerformanceRed else SuccessGreen
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurvedLineChart(
                    points = chartPoints,
                    accent = accent,
                    formatValue = { metric.format(units, it) },
                    modifier = Modifier.padding(16.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Touch and drag along the chart to inspect each month.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(24.dp))

        val avgSpend = analytics.spend.map { it.value }.average().takeIf { !it.isNaN() }
        val shownEconomies = analytics.economy.map { units.economyValue(it.value.toDouble()) }
        val bestEconomy = if (units.lowerEconomyIsBetter) {
            shownEconomies.minOrNull()
        } else {
            shownEconomies.maxOrNull()
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardCard("Avg monthly spend", modifier = Modifier.weight(1f)) {
                avgSpend?.let {
                    CountUpDecimal(
                        it.toFloat(), MaterialTheme.typography.titleLarge,
                        prefix = units.currencySymbol, decimals = 0
                    )
                } ?: Text("—", style = MaterialTheme.typography.titleLarge, color = TextSecondary)
            }
            DashboardCard("Best economy", modifier = Modifier.weight(1f)) {
                bestEconomy?.let {
                    CountUpDecimal(
                        it.toFloat(), MaterialTheme.typography.titleLarge,
                        suffix = " ${units.economyUnit}", decimals = 1, color = AccentPrimary
                    )
                } ?: Text("—", style = MaterialTheme.typography.titleLarge, color = TextSecondary)
            }
        }

        Spacer(Modifier.height(32.dp))
        ServiceCostSection(state.service, state.ownership)

        Spacer(Modifier.height(32.dp))
        DrivingSection(state.monthlyDistance, state.yearlyDistance, state.distanceOwnedKm)

        Spacer(Modifier.height(24.dp))
    }
}
