package com.potplant.garage.domain.model

// What the SCREEN sees for one fill-up: the raw facts PLUS the calculated extras.
data class FuelEntry(
    val id: Long,
    val dateMillis: Long,
    val odometerKm: Int,
    val litres: Double,
    val totalCost: Double,
    val fullTank: Boolean,
    // The next three are null for the first fill-up (or when a tank wasn't filled to full),
    // because there's nothing reliable to compare against.
    val distanceSincePreviousKm: Int?,
    val economyLPer100Km: Double?,
    val costPerKm: Double?
) {
    // Derived on demand, never stored.
    val pricePerLitre: Double get() = if (litres > 0) totalCost / litres else 0.0
}

// The totals shown at the top of the Fuel screen.
data class FuelSummary(
    val totalSpend: Double = 0.0,
    val totalLitres: Double = 0.0,
    val averageEconomy: Double? = null,  // null until we have at least two full tanks
    val costPerKm: Double? = null
)

// Turns a list of fill-ups into the summary numbers.
fun List<FuelEntry>.toSummary(): FuelSummary {
    // Only fill-ups where economy could actually be measured count towards averages.
    // (Mixing in the first fill-up would skew the average, like counting a
    // meal you never finished.)
    val measured = filter { it.economyLPer100Km != null }
    val measuredDistance = measured.sumOf { it.distanceSincePreviousKm ?: 0 }

    return FuelSummary(
        totalSpend = sumOf { it.totalCost },
        totalLitres = sumOf { it.litres },
        // Total litres ÷ total distance is more accurate than averaging the averages.
        averageEconomy = if (measuredDistance > 0)
            measured.sumOf { it.litres } / measuredDistance * 100 else null,
        costPerKm = if (measuredDistance > 0)
            measured.sumOf { it.totalCost } / measuredDistance else null
    )
}