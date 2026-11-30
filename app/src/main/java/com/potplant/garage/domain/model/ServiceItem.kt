package com.potplant.garage.domain.model

// What the SCREEN sees for one maintenance job.
data class ServiceItem(
    val id: Long,
    val title: String,       // "Oil Change"
    val dateMillis: Long,
    val odometerKm: Int,
    val cost: Double,
    val workshop: String,
    val notes: String
)