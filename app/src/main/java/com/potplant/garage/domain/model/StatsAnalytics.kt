package com.potplant.garage.domain.model

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.max

// ---------- Shared small types ----------

// A number for one calendar year (used for yearly service cost AND yearly distance).
data class YearTotal(val year: Int, val total: Double)

// A dated odometer reading, borrowed from a fuel log or a service record.
data class OdometerReading(val dateMillis: Long, val km: Int)

// ---------- Service cost analysis ----------

data class ServiceAnalytics(
    val annual: List<YearTotal> = emptyList(),
    val totalSpent: Double = 0.0,
    val jobCount: Int = 0,
    val averageCost: Double = 0.0,
    val mostExpensive: ServiceItem? = null
)

fun List<ServiceItem>.toServiceAnalytics(): ServiceAnalytics {
    if (isEmpty()) return ServiceAnalytics()

    // Bucket the jobs by year, add each bucket up, oldest year first.
    val annual = groupBy { Instant.ofEpochMilli(it.dateMillis).atZone(ZoneId.systemDefault()).year }
        .map { (year, jobs) -> YearTotal(year, jobs.sumOf { it.cost }) }
        .sortedBy { it.year }

    val total = sumOf { it.cost }
    return ServiceAnalytics(
        annual = annual,
        totalSpent = total,
        jobCount = size,
        averageCost = total / size,
        mostExpensive = maxByOrNull { it.cost }   // the single priciest job
    )
}

// ---------- Lifetime ownership cost ----------

data class OwnershipCost(
    val purchasePrice: Double,
    val fuel: Double,
    val service: Double
) {
    val runningCosts: Double get() = fuel + service
    val total: Double get() = purchasePrice + fuel + service
}

// ---------- Driving insights ----------

// Turns scattered odometer readings into "km driven in each month".
fun List<OdometerReading>.toMonthlyDistance(): List<MonthPoint> {
    if (size < 2) return emptyList() // need at least two readings to measure distance

    // 1) Oldest first. 2) An odometer can never go DOWN, so if a later reading is lower than an
    //    earlier one (a typo, or readings logged out of order), lift it to the highest so far.
    var highestSoFar = 0
    val readings = sortedBy { it.dateMillis }.map {
        highestSoFar = max(highestSoFar, it.km)
        it.copy(km = highestSoFar)
    }
    if (readings.last().km == readings.first().km) return emptyList() // car never moved

    // "What did the odometer read at moment t?" Find the two readings either side of t
    // and slide proportionally between them (linear interpolation).
    fun odometerAt(t: Long): Double {
        if (t <= readings.first().dateMillis) return readings.first().km.toDouble()
        if (t >= readings.last().dateMillis) return readings.last().km.toDouble()
        val i = readings.indexOfLast { it.dateMillis <= t }  // the reading just before t
        val before = readings[i]
        val after = readings[i + 1]                           // safe: t is earlier than the last reading
        val span = (after.dateMillis - before.dateMillis).toDouble()
        if (span == 0.0) return before.km.toDouble()
        return before.km + (after.km - before.km) * ((t - before.dateMillis) / span)
    }

    val zone = ZoneId.systemDefault()
    val firstMonth = YearMonth.from(Instant.ofEpochMilli(readings.first().dateMillis).atZone(zone))
    val lastMonth = YearMonth.from(Instant.ofEpochMilli(readings.last().dateMillis).atZone(zone))

    // Walk month by month: distance = odometer at the month's END minus odometer at its START.
    return generateSequence(firstMonth) { it.plusMonths(1) }
        .takeWhile { !it.isAfter(lastMonth) }
        .map { month ->
            val start = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val end = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
            MonthPoint(month, (odometerAt(end) - odometerAt(start)).toFloat())
        }
        .toList()
}