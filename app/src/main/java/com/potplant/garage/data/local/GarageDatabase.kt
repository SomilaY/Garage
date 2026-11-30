package com.potplant.garage.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.potplant.garage.data.local.dao.*
import com.potplant.garage.data.local.entity.*

// This is the cabinet itself: it lists every drawer (entity)
// and hands out a librarian (DAO) for each one.
@Database(
    entities = [
        CarEntity::class,
        FuelLogEntity::class,
        ServiceRecordEntity::class,
        TyreEntity::class,
        RenewalEntity::class
    ],
    version = 2,            // bump this whenever the table layout changes
    exportSchema = false    // fine for a local project; we can turn it on later
)
abstract class GarageDatabase : RoomDatabase() {
    abstract fun carDao(): CarDao
    abstract fun fuelLogDao(): FuelLogDao
    abstract fun serviceRecordDao(): ServiceRecordDao
    abstract fun tyreDao(): TyreDao
    abstract fun renewalDao(): RenewalDao
}