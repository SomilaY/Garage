package com.potplant.garage.domain.model
// What the SCREEN sees for the car.

data class Car(
    val id: Long,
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
) {
    val displayName: String get() = "$year $make $model"
}