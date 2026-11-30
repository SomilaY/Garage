package com.potplant.garage.data.local.dao

import androidx.room.*
import com.potplant.garage.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CarDao {
    // Flow = a live feed. Whenever the cars table changes, collectors get the new value.
    @Query("SELECT * FROM cars LIMIT 1")
    fun observeCar(): Flow<CarEntity?>   // null = no car yet (onboarding!)

    @Insert suspend fun insert(car: CarEntity): Long // returns the new id
    @Update suspend fun update(car: CarEntity)

    // Only moves the odometer FORWARD (WHERE currentOdometerKm < :km).
    // So logging an old receipt can never wind the car's mileage backwards.
    // This changes no table layout, so no database version bump or migration is needed.
    @Query("UPDATE cars SET currentOdometerKm = :km WHERE id = :carId AND currentOdometerKm < :km")
    suspend fun updateOdometer(carId: Long, km: Int)

    // Deleting a car also deletes all its fuel logs, services, tyres and renewals.
// That's the ON DELETE CASCADE rule we set up back in Step 2.
    @Query("DELETE FROM cars WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FuelLogDao {
    // Newest first, because the UI shows recent fill-ups at the top.
    @Query("SELECT * FROM fuel_logs WHERE carId = :carId ORDER BY dateMillis DESC")
    fun observeLogs(carId: Long): Flow<List<FuelLogEntity>>

    @Insert suspend fun insert(log: FuelLogEntity): Long
    @Delete suspend fun delete(log: FuelLogEntity)
}

@Dao
interface ServiceRecordDao {
    @Query("SELECT * FROM service_records WHERE carId = :carId ORDER BY dateMillis DESC")
    fun observeRecords(carId: Long): Flow<List<ServiceRecordEntity>>

    @Insert suspend fun insert(record: ServiceRecordEntity): Long
    @Delete suspend fun delete(record: ServiceRecordEntity)

    // Delete by id, so the screen never has to hold a database object just to remove a row.
    @Query("DELETE FROM service_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface TyreDao {
    @Query("SELECT * FROM tyres WHERE carId = :carId")
    fun observeTyres(carId: Long): Flow<List<TyreEntity>>

    // One-off read (not a live feed). Used when we need the current rows to modify them.
    @Query("SELECT * FROM tyres WHERE carId = :carId")
    suspend fun getTyres(carId: Long): List<TyreEntity>

    // How many tyres exist for this car? (0 on first visit -> we create the four wheels)
    @Query("SELECT COUNT(*) FROM tyres WHERE carId = :carId")
    suspend fun count(carId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tyre: TyreEntity)

    // Update several rows in one go. Room does this as a single transaction,
    // so a rotation can never end up "half done".
    @Update
    suspend fun updateAll(tyres: List<TyreEntity>)
}

@Dao
interface RenewalDao {
    // Live feed, soonest deadline first.
    @Query("SELECT * FROM renewals WHERE carId = :carId ORDER BY dueDateMillis ASC")
    fun observeRenewals(carId: Long): Flow<List<RenewalEntity>>

    // One-off read, used when we need to check whether a row already exists.
    @Query("SELECT * FROM renewals WHERE carId = :carId")
    suspend fun getRenewals(carId: Long): List<RenewalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(renewal: RenewalEntity)
}