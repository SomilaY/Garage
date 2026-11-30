package com.potplant.garage.data.repository

import com.potplant.garage.data.local.dao.CarDao
import com.potplant.garage.data.local.entity.CarEntity
import com.potplant.garage.domain.model.Car
import com.potplant.garage.domain.model.CarDraft
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CarRepository @Inject constructor(
    private val carDao: CarDao
) {
    // Live feed of the car (null = no car yet -> the app shows onboarding).
    fun observeCar(): Flow<Car?> = carDao.observeCar().map { it?.toCar() }

    suspend fun createCar(draft: CarDraft) {
        carDao.insert(draft.toEntity(id = 0)) // id 0 = "Room, please pick the next free number"
    }

    suspend fun updateCar(id: Long, draft: CarDraft) {
        carDao.update(draft.toEntity(id))
    }

    // Quick mileage update from the Home screen.
    suspend fun updateOdometer(carId: Long, km: Int) {
        carDao.updateOdometer(carId, km)
    }

    // Removes the car AND everything that belongs to it (cascade).
    suspend fun deleteCar(id: Long) {
        carDao.deleteById(id)
    }
}

// Two small translators between the database's shape and the screen's shape.
private fun CarEntity.toCar() = Car(
    id = id, year = year, make = make, model = model, vin = vin, registration = registration,
    purchaseDateMillis = purchaseDateMillis, purchasePrice = purchasePrice,
    purchaseOdometerKm = purchaseOdometerKm, currentOdometerKm = currentOdometerKm,
    fuelTankLitres = fuelTankLitres,
    serviceIntervalKm = serviceIntervalKm, serviceIntervalMonths = serviceIntervalMonths
)

private fun CarDraft.toEntity(id: Long) = CarEntity(
    id = id, year = year, make = make.trim(), model = model.trim(), vin = vin, registration = registration.trim(),
    purchaseDateMillis = purchaseDateMillis, purchasePrice = purchasePrice,
    purchaseOdometerKm = purchaseOdometerKm, currentOdometerKm = currentOdometerKm,
    fuelTankLitres = fuelTankLitres,
    serviceIntervalKm = serviceIntervalKm, serviceIntervalMonths = serviceIntervalMonths
)