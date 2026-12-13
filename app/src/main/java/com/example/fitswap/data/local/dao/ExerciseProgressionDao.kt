package com.example.fitswap.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.fitswap.data.local.entity.ExerciseProgressionEntity

@Dao
interface ExerciseProgressionDao {
    @Query("SELECT * FROM exercise_progression WHERE exerciseId = :exerciseId")
    suspend fun get(exerciseId: String): ExerciseProgressionEntity?

    @Upsert
    suspend fun put(entity: ExerciseProgressionEntity)
}
