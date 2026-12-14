package com.example.fitswap.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Arista dirigida "[altExerciseId] es una alternativa de [exerciseId]". El catálogo la inserta en
 * las dos direcciones (las alternativas son simétricas pero **no transitivas**, a diferencia de los
 * grupos de `substitute_links`, que no pueden representarlas sin inventar sustitutos).
 */
@Entity(
    tableName = "exercise_alternatives",
    primaryKeys = ["exerciseId", "altExerciseId"],
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["altExerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("exerciseId"), Index("altExerciseId")],
)
data class ExerciseAlternativeEntity(
    val exerciseId: String,
    val altExerciseId: String,
)
