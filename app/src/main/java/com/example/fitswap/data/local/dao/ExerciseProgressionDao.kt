package com.example.fitswap.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.fitswap.data.local.entity.ExerciseProgressionEntity

@Dao
interface ExerciseProgressionDao {
    @Query("SELECT * FROM exercise_progression WHERE exerciseId = :exerciseId")
    suspend fun get(exerciseId: String): ExerciseProgressionEntity?

    @Query("SELECT * FROM exercise_progression")
    suspend fun getAll(): List<ExerciseProgressionEntity>

    @Upsert
    suspend fun putAll(entities: List<ExerciseProgressionEntity>)

    @Upsert
    suspend fun put(entity: ExerciseProgressionEntity)

    /** Borra las decisiones de progresión (subir/igual/bajar). */
    @Query("DELETE FROM exercise_progression")
    suspend fun clearAll()
}
