package com.example.fitswap.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Exercise(
    val id: String,
    val name: String,
    val muscleGroup: String,
    val equipment: String,
    val tags: List<String> = emptyList(),
    val type: ExerciseType = ExerciseType.STRENGTH,
    /** Slug en inglés del catálogo (`exercises.json`); nulo para ejercicios creados por el usuario. */
    val slug: String? = null,
    /** Indicaciones de técnica del catálogo (texto en español). */
    val notes: String? = null,
    /** Músculos primarios (slugs de `muscles.json`); vacío para ejercicios del usuario. */
    val primaryMuscles: List<String> = emptyList(),
    /** Compuesto/aislamiento según el catálogo; nulo si se desconoce (ejercicios del usuario, cardio,
     * movilidad). Decide el descanso entre ejercicios (ver `BetweenExercisesRest`). */
    val mechanics: ExerciseMechanics? = null,
)
