package com.potplant.garage.data.repository

import com.potplant.garage.data.local.dao.TyreDao
import com.potplant.garage.data.local.entity.TyreEntity
import com.potplant.garage.data.local.entity.TyrePosition
import com.potplant.garage.domain.model.TYRE_NEW_TREAD_MM
import com.potplant.garage.domain.model.TyreInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TyreRepository @Inject constructor(
    private val tyreDao: TyreDao
) {
    fun observeTyres(carId: Long): Flow<List<TyreInfo>> =
        tyreDao.observeTyres(carId).map { rows ->
            rows.map {
                TyreInfo(it.id, it.position, it.brand, it.treadDepthMm, it.pressurePsi, it.fittedDateMillis)
            }
        }

    // First visit: create the four wheels as "new" tyres so the screen has something to show.
    // These are starting values; the user corrects them with "Update reading".
    suspend fun ensureTyres(carId: Long) {
        if (tyreDao.count(carId) > 0) return
        TyrePosition.entries.forEach { position ->
            tyreDao.upsert(
                TyreEntity(
                    carId = carId, position = position,
                    treadDepthMm = TYRE_NEW_TREAD_MM, pressurePsi = 32.0,
                    fittedDateMillis = System.currentTimeMillis()
                )
            )
        }
    }

    // ROTATE: each tyre moves to its partner position on the same side (front <-> rear).
    // We don't move any data around. We just change each row's `position` label.
    suspend fun rotate(carId: Long) {
        val moved = tyreDao.getTyres(carId).map { it.copy(position = it.position.rotated()) }
        tyreDao.updateAll(moved)
    }

    // LOG PRESSURES: set the pressure on all four wheels at once.
    suspend fun logPressures(carId: Long, pressures: Map<TyrePosition, Double>) {
        val updated = tyreDao.getTyres(carId).map { tyre ->
            pressures[tyre.position]?.let { tyre.copy(pressurePsi = it) } ?: tyre
        }
        tyreDao.updateAll(updated)
    }

    // UPDATE READING: the user measured tread and/or pressure on ONE wheel.
    suspend fun updateReading(carId: Long, position: TyrePosition, treadMm: Double, psi: Double) {
        val tyre = tyreDao.getTyres(carId).firstOrNull { it.position == position } ?: return
        tyreDao.upsert(tyre.copy(treadDepthMm = treadMm, pressurePsi = psi))
    }

    // REPLACE: fit a brand-new tyre. Full tread, fitted today.
    suspend fun replace(carId: Long, position: TyrePosition, brand: String) {
        val tyre = tyreDao.getTyres(carId).firstOrNull { it.position == position } ?: return
        tyreDao.upsert(
            tyre.copy(
                brand = brand.trim(),
                treadDepthMm = TYRE_NEW_TREAD_MM,
                fittedDateMillis = System.currentTimeMillis()
            )
        )
    }
}

// Front-left swaps with rear-left, front-right with rear-right.
private fun TyrePosition.rotated(): TyrePosition = when (this) {
    TyrePosition.FRONT_LEFT -> TyrePosition.REAR_LEFT
    TyrePosition.REAR_LEFT -> TyrePosition.FRONT_LEFT
    TyrePosition.FRONT_RIGHT -> TyrePosition.REAR_RIGHT
    TyrePosition.REAR_RIGHT -> TyrePosition.FRONT_RIGHT
}