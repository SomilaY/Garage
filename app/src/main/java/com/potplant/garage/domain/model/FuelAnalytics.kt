package com.potplant.garage.domain.model

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

// One dot on a chart: a month and a number.
data class MonthPoint(val month: YearMonth, val value: Float)

// The three series the chart can show.
data class FuelAnalytics(
    val spend: List<MonthPoint> = emptyList(),       // rands spent per month
    val economy: List<MonthPoint> = emptyList(),     // litres per 100 km per month
    val costPerKm: List<MonthPoint> = emptyList()    // rands per km per month
)

// Crunches the fill-ups (which already carry per-fill economy) into monthly figures.
fun List<FuelEntry>.toAnalytics(): FuelAnalytics {

    fun monthOf(entry: FuelEntry): YearMonth =
        YearMonth.from(Instant.ofEpochMilli(entry.dateMillis).atZone(ZoneId.systemDefault()))

    // SPEND: add up every fill-up's cost within each month.
    val spend = groupBy { monthOf(it) }
        .map { (month, list) -> MonthPoint(month, list.sumOf { it.totalCost }.toFloat()) }
        .sortedBy { it.month }

    // ECONOMY + COST/KM can only use fill-ups where we know the distance driven
    // (so the very first fill-up, and partial fills, are left out).
    val measured = filter { it.economyLPer100Km != null && (it.distanceSincePreviousKm ?: 0) > 0 }
        .groupBy { monthOf(it) }

    // For each month: total litres / total distance (more accurate than averaging averages).
    val economy = measured.map { (month, list) ->
        val distance = list.sumOf { it.distanceSincePreviousKm ?: 0 }
        MonthPoint(month, (list.sumOf { it.litres } / distance * 100).toFloat())
    }.sortedBy { it.month }

    val costPerKm = measured.map { (month, list) ->
        val distance = list.sumOf { it.distanceSincePreviousKm ?: 0 }
        MonthPoint(month, (list.sumOf { it.totalCost } / distance).toFloat())
    }.sortedBy { it.month }

    return FuelAnalytics(spend, economy, costPerKm)
}