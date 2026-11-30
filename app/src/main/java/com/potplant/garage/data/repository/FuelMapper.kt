package com.potplant.garage.data.repository

import com.potplant.garage.data.local.entity.FuelLogEntity
import com.potplant.garage.domain.model.FuelEntry

// Converts raw database rows into FuelEntry objects with economy calculated.
fun List<FuelLogEntity>.toFuelEntries(): List<FuelEntry> {
    // Work OLDEST -> NEWEST so each fill-up can look back at the one before it.
    // We sort by odometer because it only ever goes up, which makes it more
    // trustworthy than dates (a user might log an old receipt later).
    val oldestFirst = sortedBy { it.odometerKm }

    val entries = oldestFirst.mapIndexed { index, log ->
        // getOrNull(-1) safely gives null for the very first item.
        val previous = oldestFirst.getOrNull(index - 1)
        val distance = previous?.let { log.odometerKm - it.odometerKm }

        // All four conditions must hold for the maths to be trustworthy:
        // this tank is full, the previous one was full, and we actually moved.
        val canCalculate = log.fullTank &&
                previous?.fullTank == true &&
                distance != null && distance > 0

        FuelEntry(
            id = log.id,
            dateMillis = log.dateMillis,
            odometerKm = log.odometerKm,
            litres = log.litres,
            totalCost = log.totalCost,
            fullTank = log.fullTank,
            distanceSincePreviousKm = distance,
            economyLPer100Km = if (canCalculate) log.litres / distance!! * 100 else null,
            costPerKm = if (canCalculate) log.totalCost / distance!! else null
        )
    }

    // The screen wants NEWEST first.
    return entries.reversed()
}