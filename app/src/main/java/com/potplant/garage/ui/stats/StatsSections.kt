package com.potplant.garage.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.potplant.garage.domain.model.MonthPoint
import com.potplant.garage.domain.model.OwnershipCost
import com.potplant.garage.domain.model.ServiceAnalytics
import com.potplant.garage.domain.model.YearTotal
import com.potplant.garage.ui.common.CountUpDecimal
import com.potplant.garage.ui.components.DashboardCard
import com.potplant.garage.ui.theme.*
import com.potplant.garage.ui.units.LocalUnits
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------------------------------------------------------------------------
// Small building blocks shared by both sections
// ---------------------------------------------------------------------------

// A titled glass card that holds a chart or a group of figures.
@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

// Friendly message for when there isn't enough data yet.
@Composable
private fun HintCard(text: String) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(20.dp)
        )
    }
}

// ---------------------------------------------------------------------------
// SERVICE COSTS
// ---------------------------------------------------------------------------

@Composable
fun ServiceCostSection(service: ServiceAnalytics, ownership: OwnershipCost?) {
    val units = LocalUnits.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Service costs", style = MaterialTheme.typography.titleMedium)

        if (service.jobCount == 0) {
            HintCard("Log a job on the Service tab and your cost breakdown will appear here.")
        } else {
            SectionCard("Annual service costs") {
                GlassBarChart(
                    // takeLast(6): only the six most recent years, so bars never get cramped.
                    bars = service.annual.takeLast(6).map { BarItem(it.year.toString(), it.total.toFloat()) },
                    accent = ElectricBlue,
                    formatValue = { units.money(it.toDouble()) } // %,.0f = thousands separators, no decimals
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardCard("Average per job", modifier = Modifier.weight(1f)) {
                    CountUpDecimal(
                        service.averageCost.toFloat(), MaterialTheme.typography.titleLarge,
                        prefix = units.currencySymbol, decimals = 0
                    )
                }
                DashboardCard("Most expensive", modifier = Modifier.weight(1f)) {
                    service.mostExpensive?.let { job ->
                        Column {
                            CountUpDecimal(
                                job.cost.toFloat(), MaterialTheme.typography.titleLarge,
                                prefix = units.currencySymbol, decimals = 0, color = PerformanceRed
                            )
                            Text(
                                job.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // `?.let` = "only if there IS an ownership figure".
        ownership?.let { OwnershipCard(it) }
    }
}

@Composable
private fun OwnershipCard(cost: OwnershipCost) {
    val units = LocalUnits.current
    SectionCard("Lifetime ownership cost") {
        CountUpDecimal(
            cost.total.toFloat(), MaterialTheme.typography.displaySmall,
            prefix = units.currencySymbol, decimals = 0, color = AccentPrimary
        )
        Spacer(Modifier.height(16.dp))

        CostRow("Purchase price", cost.purchasePrice, TextSecondary)
        CostRow("Fuel", cost.fuel, AccentPrimary)
        CostRow("Service", cost.service, ElectricBlue)

        Spacer(Modifier.height(20.dp))
        Text("Running costs split", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Spacer(Modifier.height(8.dp))
        // We leave the purchase price OUT of this bar: it's so large it would squash
        // the fuel and service slices into invisible slivers.
        GlassSplitBar(
            listOf(
                cost.fuel.toFloat() to AccentPrimary,
                cost.service.toFloat() to ElectricBlue
            )
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Based on the fuel and service costs you've logged so far.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

// "● Fuel ............ R7 450"
@Composable
private fun CostRow(label: String, amount: Double, dotColor: Color) {
    val units = LocalUnits.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
        Spacer(Modifier.width(10.dp))
        Text(label, color = TextSecondary, modifier = Modifier.weight(1f))
        Text(units.money(amount))
    }
}

// ---------------------------------------------------------------------------
// DRIVING INSIGHTS
// ---------------------------------------------------------------------------

@Composable
fun DrivingSection(
    monthly: List<MonthPoint>,
    yearly: List<YearTotal>,
    distanceOwnedKm: Int
) {
    val units = LocalUnits.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Driving insights", style = MaterialTheme.typography.titleMedium)

        if (monthly.isEmpty()) {
            HintCard(
                "Driving insights need odometer readings from at least two different days. " +
                        "They come from your fuel and service logs."
            )
        } else {
            // Turn monthly distances into chart points (same labelling trick as the fuel chart).
            val chartPoints = remember(monthly) {
                val short = DateTimeFormatter.ofPattern("MMM", Locale.getDefault())
                val full = DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())
                monthly.map { ChartPoint(it.month.format(short), it.month.format(full), it.value) }
            }

            // REUSING the Step 9 chart: a different shape of data, zero new chart code.
            SectionCard("Monthly distance") {
                CurvedLineChart(
                    points = chartPoints,
                    accent = AccentPrimary,
                    formatValue = { units.distance(it.toDouble()) }
                )
            }

            SectionCard("Yearly distance") {
                GlassBarChart(
                    bars = yearly.takeLast(6).map { BarItem(it.year.toString(), it.total.toFloat()) },
                    accent = SuccessGreen,
                    formatValue = { units.distance(it.toDouble()) }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardCard("Distance owned", modifier = Modifier.weight(1f)) {
                CountUpDecimal(
                    units.distanceValue(distanceOwnedKm.toDouble()).toFloat(), MaterialTheme.typography.titleLarge,
                    suffix = " ${units.distanceUnit}", decimals = 0
                )
            }
            DashboardCard("Avg per month", modifier = Modifier.weight(1f)) {
                val average = monthly.map { it.value }.average().takeIf { !it.isNaN() }
                average?.let {
                    CountUpDecimal(units.distanceValue(it).toFloat(), MaterialTheme.typography.titleLarge, suffix = " ${units.distanceUnit}", decimals = 0)
                } ?: Text("—", style = MaterialTheme.typography.titleLarge, color = TextSecondary)
            }
        }
    }
}