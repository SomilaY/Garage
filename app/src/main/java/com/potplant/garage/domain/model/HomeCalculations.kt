package com.potplant.garage.domain.model

import com.potplant.garage.data.local.entity.RenewalType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// NEXT SERVICE
// ---------------------------------------------------------------------------

data class NextService(
    val daysRemaining: Long,   // negative = past the due date
    val kmRemaining: Int,      // negative = past the due distance
    val baseDateMillis: Long = 0L // date the countdown started from
) {
    // Whichever limit is closer decides how worried the card looks.
    // (Reuses the same status words as the Renewals screen.)
    val status: RenewalStatus
        get() = when {
            daysRemaining < 0 || kmRemaining < 0 -> RenewalStatus.OVERDUE
            daysRemaining <= 14 || kmRemaining <= 500 -> RenewalStatus.URGENT
            daysRemaining <= 45 || kmRemaining <= 1_500 -> RenewalStatus.SOON
            else -> RenewalStatus.OK
        }
}

fun calculateNextService(car: Car, services: List<ServiceItem>): NextService {
    // The starting line for the countdown: the most recent logged job,
    // or the day you bought the car if nothing has been logged yet.
    val last = services.maxByOrNull { it.dateMillis }
    val baseDateMillis = last?.dateMillis ?: car.purchaseDateMillis
    val baseOdometer = last?.odometerKm ?: car.purchaseOdometerKm

    // Due DATE = start date + the plan's months.
    val dueDate = Instant.ofEpochMilli(baseDateMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        .plusMonths(car.serviceIntervalMonths.toLong())
    val days = ChronoUnit.DAYS.between(LocalDate.now(), dueDate)

    // Due DISTANCE = start odometer + the plan's km. Km left = that minus where the odometer is now.
    val km = baseOdometer + car.serviceIntervalKm - car.currentOdometerKm

    return NextService(days, km, baseDateMillis)
}

// ---------------------------------------------------------------------------
// ESTIMATED FUEL LEVEL
// ---------------------------------------------------------------------------

// `entries` is newest first, exactly as the fuel repository returns it.
// Returns null whenever we can't make an honest estimate.
fun estimateFuelLevelPercent(
    car: Car,
    entries: List<FuelEntry>,
    averageEconomy: Double?          // litres per 100 km
): Int? {
    val last = entries.firstOrNull() ?: return null
    if (!last.fullTank) return null                 // we only know the level after a FULL tank
    val economy = averageEconomy ?: return null     // no measured economy yet -> no estimate

    val distanceSince = (car.currentOdometerKm - last.odometerKm).coerceAtLeast(0)
    val litresUsed = distanceSince * economy / 100.0
    val fractionLeft = 1.0 - litresUsed / car.fuelTankLitres

    // Clamp: you can't have less than empty or more than full.
    return (fractionLeft * 100).coerceIn(0.0, 100.0).roundToInt()
}

// ---------------------------------------------------------------------------
// SOONEST DEADLINE (for the widget)
// ---------------------------------------------------------------------------

data class Deadline(val label: String, val daysRemaining: Long)

private fun RenewalType.shortLabel() = when (this) {
    RenewalType.INSURANCE -> "Insurance"
    RenewalType.LICENSE -> "Licence"
    RenewalType.ROADWORTHY -> "Roadworthy"
    RenewalType.WARRANTY -> "Warranty"
}

// Looks at every dated renewal plus the next service and returns whichever is closest.
fun soonestDeadline(renewals: List<RenewalItem>, nextService: NextService?): Deadline? {
    val candidates = buildList {
        renewals.forEach { renewal ->
            renewal.daysRemaining?.let { add(Deadline(renewal.type.shortLabel(), it)) }
        }
        nextService?.let { service ->
            // Distance overdue means service is due now, even if its date is still ahead.
            val days = if (service.status == RenewalStatus.OVERDUE) {
                minOf(service.daysRemaining, 0L)
            } else {
                service.daysRemaining
            }
            add(Deadline("Service", days))
        }
    }
    return candidates.minByOrNull { it.daysRemaining }
}