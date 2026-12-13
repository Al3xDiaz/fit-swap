package com.example.fitswap.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** v6 → v7: tabla `exercise_progression` (decisión de subir/mantener/bajar peso). Aditiva: no toca
 * ningún dato existente. */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `exercise_progression` (" +
                "`exerciseId` TEXT NOT NULL, `decision` TEXT NOT NULL, `date` TEXT NOT NULL, " +
                "PRIMARY KEY(`exerciseId`))"
        )
    }
}
