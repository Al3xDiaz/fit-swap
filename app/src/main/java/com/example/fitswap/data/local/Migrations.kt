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

/** v7 → v8: columna `exercises.mechanics` (compound/isolation, nullable). Aditiva: las filas
 * existentes quedan en NULL (= descanso por defecto) hasta que `CatalogSeeder` (catálogo v5) las
 * rellene con un upsert. Añadir `ExerciseType.MOBILITY` no requiere cambio de esquema porque
 * `exercises.type` es TEXT. */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `mechanics` TEXT")
    }
}
