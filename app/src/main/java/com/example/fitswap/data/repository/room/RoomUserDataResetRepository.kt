package com.example.fitswap.data.repository.room

import androidx.room.withTransaction
import com.example.fitswap.data.local.FitSwapDatabase
import com.example.fitswap.data.repository.UserDataResetRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Una sola transacción: o se borra todo o no se borra nada. Solo se vacían tablas de datos de
 * usuario con `DELETE` explícito; nunca `exercises`, `exercise_alternatives`, `substitute_links`,
 * `routines`, `routine_days`, `routine_exercises` ni `catalog_meta` (las FK de las tablas de
 * usuario apuntan hacia `exercises` con CASCADE, es decir, borrar hijos no afecta al padre; y no
 * se usa `REPLACE`, que sí dispararía cascadas). Los pesos efectivos salen del historial, así que
 * vaciarlo también los restablece.
 */
@Singleton
class RoomUserDataResetRepository @Inject constructor(
    private val database: FitSwapDatabase,
) : UserDataResetRepository {

    override suspend fun clearUserData() {
        database.withTransaction {
            database.setDao().clearAll()
            database.historyDao().clearAll()
            database.cardioSessionDao().clearAll()
            database.exerciseProgressionDao().clearAll()
            database.bodyMeasurementDao().clearAll()
            database.bodyProfileDao().clearAll()
            database.noteDao().clearAll()
            database.galleryDao().clearAll()
        }
    }
}
