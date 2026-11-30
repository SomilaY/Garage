package com.potplant.garage.data.repository

import com.potplant.garage.data.local.dao.CarDao
import com.potplant.garage.data.local.dao.ServiceRecordDao
import com.potplant.garage.data.local.entity.ServiceRecordEntity
import com.potplant.garage.domain.model.ServiceItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

// The head waiter for everything maintenance-related.
@Singleton
class ServiceRepository @Inject constructor(
    private val serviceDao: ServiceRecordDao,
    private val carDao: CarDao
) {
    // Live feed of service jobs, newest first (the DAO already sorts them).
    fun observeItems(carId: Long): Flow<List<ServiceItem>> =
        serviceDao.observeRecords(carId).map { rows ->
            rows.map {
                ServiceItem(it.id, it.title, it.dateMillis, it.odometerKm, it.cost, it.workshop, it.notes)
            }
        }

    suspend fun addRecord(
        carId: Long,
        title: String,
        dateMillis: Long,
        odometerKm: Int,
        cost: Double,
        workshop: String,
        notes: String
    ) {
        serviceDao.insert(
            ServiceRecordEntity(
                carId = carId, title = title, dateMillis = dateMillis,
                odometerKm = odometerKm, cost = cost,
                workshop = workshop.trim(), notes = notes.trim()
            )
        )
        // Only ever moves the odometer forward, so logging an OLD service
        // (say, from 2 years ago) can't wind the car's mileage backwards.
        carDao.updateOdometer(carId, odometerKm)
    }

    suspend fun delete(id: Long) = serviceDao.deleteById(id)
}