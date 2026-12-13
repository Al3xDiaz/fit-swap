package com.example.fitswap.data.catalog

import com.example.fitswap.domain.model.ExerciseMedia
import kotlinx.serialization.Serializable

/**
 * DTOs de los JSON del catálogo (`app/src/main/assets/catalog/`, generados desde la carpeta
 * `rutina/` con `tools/build_app_assets.py`). Solo declaran los campos que la app usa; el resto de
 * las claves del JSON (scores, heurísticas, etc.) se ignoran al parsear.
 */
@Serializable
data class CatalogMuscleDto(val id: Int, val slug: String, val name: String, val group: String = "")

@Serializable
data class CatalogAccessoryDto(val slug: String, val use: String)

@Serializable
data class CatalogExerciseDto(
    val id: Int,
    val slug: String,
    val name: String,
    val equipment: List<String> = emptyList(),
    val accessories: List<CatalogAccessoryDto> = emptyList(),
    val primaryMuscles: List<String> = emptyList(),
    val secondaryMuscles: List<String> = emptyList(),
    val repRange: List<Int> = emptyList(),
    val repUnit: String = "reps",
    val alternatives: List<Int> = emptyList(),
    val notes: String? = null,
    val media: ExerciseMedia? = null,
    /** `compound` o `isolation`; ausente en los ejercicios de movilidad. */
    val mechanics: String? = null,
    /** `strength` (por defecto) o `mobility` (bloque de movilidad dinámica, sin series ni pesos). */
    val type: String = "strength",
)

@Serializable
data class CatalogPhaseDto(val phase: String, val min: Int, val rpe: Int)

@Serializable
data class CatalogProtocolDto(
    val type: String,
    val machine: String = "",
    val totalMin: Int,
    val phases: List<CatalogPhaseDto> = emptyList(),
)

@Serializable
data class CatalogWarmupDto(val reps: Int, val pctWorking: Int)

@Serializable
data class CatalogBlockDto(
    val type: String,
    val order: Int,
    val position: String? = null,
    val protocol: CatalogProtocolDto? = null,
    val exerciseId: Int? = null,
    val sets: Int = 0,
    val reps: List<Int> = emptyList(),
    val rir: List<Int> = emptyList(),
    val restSec: Int? = null,
    val warmupSets: List<CatalogWarmupDto> = emptyList(),
    val lastSetRir: Int? = null,
    /** Solo bloques `mobility`: dosis sugerida como texto libre (p. ej. "6-8 por pierna"). */
    val dose: String? = null,
)

@Serializable
data class CatalogDayDto(
    val weekDay: String,
    val slug: String,
    val focus: String = "",
    val description: String = "",
    val blocks: List<CatalogBlockDto>,
)

@Serializable
data class CatalogRoutineDto(
    val name: String,
    val slug: String,
    val description: String = "",
    val days: List<CatalogDayDto>,
)

@Serializable
data class CatalogVersionDto(val version: Int)
