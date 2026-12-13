package com.example.fitswap.domain.model

import kotlinx.serialization.Serializable

/** Imagen demostrativa de un ejercicio, con los datos de autoría/licencia que exige su licencia
 * (hoy CC BY-SA, vía wger.de — ver `rutina/media-open-license.json`). La imagen se enlaza, no se
 * copia al APK; la atribución debe mostrarse junto a ella. */
@Serializable
data class ExerciseImage(
    val url: String,
    val author: String,
    val license: String,
    val licenseUrl: String,
    val sourceUrl: String,
)

/** [match] es "exact" (mismo ejercicio) o "approximate" (variante: otro equipo o posición). */
@Serializable
data class ExerciseMedia(
    val match: String,
    val images: List<ExerciseImage>,
) {
    val isApproximate: Boolean get() = match == "approximate"
}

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
    /** Imágenes con licencia abierta, o nulo si el ejercicio no tiene. */
    val media: ExerciseMedia? = null,
    /** Compuesto/aislamiento según el catálogo; nulo si se desconoce (ejercicios del usuario, cardio,
     * movilidad). Decide el descanso entre ejercicios (ver `BetweenExercisesRest`). */
    val mechanics: ExerciseMechanics? = null,
)
