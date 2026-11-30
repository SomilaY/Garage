package com.potplant.garage.domain.model

// The contents of the "add / edit car" form once it has been filled in and validated.
// It's a Car without an id, because a brand-new car doesn't have one until it's saved.
data class CarDraft(
    val year: Int,
    val make: String,
    val model: String,
    val vin: String,
    val registration: String,
    val purchaseDateMillis: Long,
    val purchasePrice: Double,
    val purchaseOdometerKm: Int,
    val currentOdometerKm: Int,
    val fuelTankLitres: Double,
    val serviceIntervalKm: Int,
    val serviceIntervalMonths: Int
)