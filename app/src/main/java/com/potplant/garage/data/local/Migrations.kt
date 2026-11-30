package com.potplant.garage.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// The carpenter's instructions for going from database version 1 to version 2:
// "add two new drawers to the cars cabinet, and give every existing car the default values".
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE cars ADD COLUMN serviceIntervalKm INTEGER NOT NULL DEFAULT 15000")
        db.execSQL("ALTER TABLE cars ADD COLUMN serviceIntervalMonths INTEGER NOT NULL DEFAULT 12")
    }
}