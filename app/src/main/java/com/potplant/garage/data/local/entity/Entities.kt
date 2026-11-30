package com.potplant.garage.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// ---------------------------------------------------------------
// CAR: the "parent" folder. Everything else points back to this.
// ---------------------------------------------------------------
@Entity(tableName = "cars")
data class CarEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0, // Room fills this in for us
    val year: Int,                // 2023
    val make: String,             // "BMW"
    val model: String,            // "M340i"
    val vin: String = "",
    val registration: String = "",
    val purchaseDateMillis: Long, // dates stored as "milliseconds since 1970" (simple + sortable)
    val purchasePrice: Double,
    val purchaseOdometerKm: Int,
    val currentOdometerKm: Int,
    val fuelTankLitres: Double = 60.0,
    // New in database version 2. Defaults must match the migration SQL.
    @ColumnInfo(defaultValue = "15000") val serviceIntervalKm: Int = 15_000,
    @ColumnInfo(defaultValue = "12") val serviceIntervalMonths: Int = 12
)

// ---------------------------------------------------------------
// FUEL LOG: one row per fill-up.
// Note: NO "economy" column. We calculate it from the gap between
// two consecutive odometer readings later.
// ---------------------------------------------------------------
@Entity(
    tableName = "fuel_logs",
    foreignKeys = [
        ForeignKey(
            entity = CarEntity::class,
            parentColumns = ["id"],
            childColumns = ["carId"],
            onDelete = ForeignKey.CASCADE // delete a car -> its fuel logs go too (no orphans)
        )
    ],
    indices = [Index("carId")] // makes "all logs for car X" fast
)
data class FuelLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val carId: Long,              // which car this fill-up belongs to
    val dateMillis: Long,
    val odometerKm: Int,          // reading at the pump
    val litres: Double,
    val totalCost: Double,
    val fullTank: Boolean = true  // economy maths only works between full tanks
)

// ---------------------------------------------------------------
// SERVICE RECORD: oil change, brake pads, etc.
// ---------------------------------------------------------------
@Entity(
    tableName = "service_records",
    foreignKeys = [ForeignKey(CarEntity::class, ["id"], ["carId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("carId")]
)
data class ServiceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val carId: Long,
    val title: String,            // "Oil Change"
    val dateMillis: Long,
    val odometerKm: Int,
    val cost: Double,
    val workshop: String = "",
    val notes: String = ""        // shown when the timeline card expands
)

// ---------------------------------------------------------------
// TYRE: four rows per car, one per wheel position.
// ---------------------------------------------------------------
enum class TyrePosition { FRONT_LEFT, FRONT_RIGHT, REAR_LEFT, REAR_RIGHT }

@Entity(
    tableName = "tyres",
    foreignKeys = [ForeignKey(CarEntity::class, ["id"], ["carId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("carId")]
)
data class TyreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val carId: Long,
    val position: TyrePosition,   // Room stores enums automatically
    val brand: String = "",
    val treadDepthMm: Double,     // we turn this into a "92%" health figure in code
    val pressurePsi: Double,
    val fittedDateMillis: Long
)

// ---------------------------------------------------------------
// RENEWAL: anything with a deadline.
// ---------------------------------------------------------------
enum class RenewalType { INSURANCE, LICENSE, ROADWORTHY, WARRANTY }

@Entity(
    tableName = "renewals",
    foreignKeys = [ForeignKey(CarEntity::class, ["id"], ["carId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("carId")]
)
data class RenewalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val carId: Long,
    val type: RenewalType,
    val dueDateMillis: Long       // "32 Days Remaining" is calculated from this
)
