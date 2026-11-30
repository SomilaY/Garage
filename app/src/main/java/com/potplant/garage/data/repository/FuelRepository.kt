package com.potplant.garage.data.repository

import com.potplant.garage.data.local.dao.CarDao
import com.potplant.garage.data.local.dao.FuelLogDao
import com.potplant.garage.data.local.entity.FuelLogEntity
import com.potplant.garage.domain.model.FuelEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

// The head waiter for everything fuel-related.
@Singleton
class FuelRepository @Inject constructor(
    private val fuelLogDao: FuelLogDao,
    private val carDao: CarDao
) {
    // A live feed: every time a fill-up is added, this emits a freshly calculated list.
    fun observeEntries(carId: Long): Flow<List<FuelEntry>> =
        fuelLogDao.observeLogs(carId).map { it.toFuelEntries() }

    suspend fun addFillUp(
        carId: Long,
        odometerKm: Int,
        litres: Double,
        totalCost: Double,
        fullTank: Boolean,
        dateMillis: Long
    ) {
        fuelLogDao.insert(
            FuelLogEntity(
                carId = carId,
                dateMillis = dateMillis,
                odometerKm = odometerKm,
                litres = litres,
                totalCost = totalCost,
                fullTank = fullTank
            )
        )
        // Keep the car's own odometer in step with what the user just entered.
        carDao.updateOdometer(carId, odometerKm)
    }
}