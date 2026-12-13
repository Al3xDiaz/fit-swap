package com.example.fitswap.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.fitswap.data.local.entity.ExerciseAlternativeEntity
import com.example.fitswap.data.local.entity.ExerciseEntity
import com.example.fitswap.data.local.entity.SubstituteLinkEntity

@Dao
interface SubstituteDao {
    @Query("SELECT COUNT(*) FROM substitute_links")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(links: List<SubstituteLinkEntity>)

    @Query("SELECT groupId FROM substitute_links WHERE exerciseId = :exerciseId")
    suspend fun groupsFor(exerciseId: String): List<String>

    @Query(
        """
        SELECT DISTINCT e.* FROM exercises e
        INNER JOIN substitute_links l ON l.exerciseId = e.id
        WHERE l.groupId IN (:groupIds) AND e.id != :excludingExerciseId
        """
    )
    suspend fun exercisesInGroups(groupIds: List<String>, excludingExerciseId: String): List<ExerciseEntity>

    @Query("DELETE FROM substitute_links WHERE exerciseId = :exerciseId")
    suspend fun deleteAllForExercise(exerciseId: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAlternatives(alternatives: List<ExerciseAlternativeEntity>)

    @Query("SELECT * FROM exercise_alternatives")
    suspend fun allAlternatives(): List<ExerciseAlternativeEntity>

    @Query("DELETE FROM exercise_alternatives WHERE exerciseId IN (:exerciseIds)")
    suspend fun deleteAlternativesFor(exerciseIds: List<String>)

    @Query(
        """
        SELECT e.* FROM exercises e
        INNER JOIN exercise_alternatives a ON a.altExerciseId = e.id
        WHERE a.exerciseId = :exerciseId
        ORDER BY e.name
        """
    )
    suspend fun alternativesFor(exerciseId: String): List<ExerciseEntity>
}
