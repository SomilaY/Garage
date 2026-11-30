package com.potplant.garage.data.repository

import com.potplant.garage.data.local.dao.RenewalDao
import com.potplant.garage.data.local.entity.RenewalEntity
import com.potplant.garage.data.local.entity.RenewalType
import com.potplant.garage.domain.model.RenewalItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RenewalRepository @Inject constructor(
    private val renewalDao: RenewalDao
) {
    // ALWAYS returns all four types, in a fixed order, even ones never set.
    // (The database only holds rows the user has filled in; the screen
    //  wants four cards regardless, so we fill the gaps with "not set".)
    fun observeItems(carId: Long): Flow<List<RenewalItem>> =
        renewalDao.observeRenewals(carId).map { rows ->
            RenewalType.entries.map { type ->
                RenewalItem(type, rows.firstOrNull { it.type == type }?.dueDateMillis)
            }
        }

    // Set (or change) one due date: update the row if it exists, otherwise create it.
    suspend fun setDueDate(carId: Long, type: RenewalType, dueDateMillis: Long) {
        val existing = renewalDao.getRenewals(carId).firstOrNull { it.type == type }
        renewalDao.upsert(
            existing?.copy(dueDateMillis = dueDateMillis)
                ?: RenewalEntity(carId = carId, type = type, dueDateMillis = dueDateMillis)
        )
    }
}