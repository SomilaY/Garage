package com.potplant.garage.di

import android.content.Context
import androidx.room.Room
import com.potplant.garage.data.local.GarageDatabase
import com.potplant.garage.data.local.MIGRATION_1_2
import com.potplant.garage.data.local.dao.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// A Module is the manager's instruction sheet:
// "when someone asks for X, here's how to make it."
@Module
@InstallIn(SingletonComponent::class) // lives as long as the whole app
object DatabaseModule {

    // @Singleton = build it ONCE, reuse forever.
    // Two databases open at once would be like two kitchens sharing one fridge.
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): GarageDatabase =
        Room.databaseBuilder(context, GarageDatabase::class.java, "garage.db")
            .addMigrations(MIGRATION_1_2)   // <- new line
            .build()

    // Each librarian (DAO) is simply pulled out of the database object.
    @Provides fun provideCarDao(db: GarageDatabase): CarDao = db.carDao()
    @Provides fun provideFuelLogDao(db: GarageDatabase): FuelLogDao = db.fuelLogDao()
    @Provides fun provideServiceDao(db: GarageDatabase): ServiceRecordDao = db.serviceRecordDao()
    @Provides fun provideTyreDao(db: GarageDatabase): TyreDao = db.tyreDao()
    @Provides fun provideRenewalDao(db: GarageDatabase): RenewalDao = db.renewalDao()
}