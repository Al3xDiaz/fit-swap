package com.example.fitswap.domain.model

import java.time.DayOfWeek
import kotlinx.serialization.Serializable

/** Una serie de calentamiento/aproximación: [reps] repeticiones al [pctWorking] % del peso de trabajo. */
@Serializable
data class WarmupStage(val reps: Int, val pctWorking: Int)

/** Una fase de un bloque de cardio por intervalos (ej. 4 min a RPE 8). [phase]: easy, high, recovery, warmup. */
@Serializable
data class CardioPhase(val phase: String, val min: Int, val rpe: Int)

@Serializable
data class RoutineExercise(
    val id: String,
    val exercise: Exercise,
    val approachSets: Int,
    val effectiveSets: Int,
    val effectiveRepsLabel: String,
    val approachGuideline: String? = null,
    val restLabel: String,
    val usesStraps: Boolean = false,
    val notes: String? = null,
    /** Rango de repeticiones objetivo. Si [repsMin] no es nulo, `SetPlanner` usa estos campos
     * estructurados en vez de interpretar las etiquetas de texto (rutinas del catálogo nuevo). */
    val repsMin: Int? = null,
    val repsMax: Int? = null,
    /** Repeticiones en reserva objetivo (rango) para las series efectivas. */
    val rirMin: Int? = null,
    val rirMax: Int? = null,
    /** RIR de la última serie efectiva (0 = al fallo), o nulo si no hay una regla especial. */
    val lastSetRir: Int? = null,
    /** Descanso entre series de este ejercicio; nulo = usar el ajuste global. */
    val restSeconds: Int? = null,
    /** Series de calentamiento con su % del peso de trabajo (vacío = sin calentamiento propio). */
    val warmupStages: List<WarmupStage> = emptyList(),
    /** Fases del bloque de cardio (vacío para ejercicios de fuerza). */
    val cardioPhases: List<CardioPhase> = emptyList(),
) {
    /** `true` si el ejercicio trae la estructura nueva (rango de reps, RIR, descanso por ejercicio). */
    val hasStructuredScheme: Boolean get() = repsMin != null
}

@Serializable
data class RoutineDay(
    val id: String,
    val name: String,
    val exercises: List<RoutineExercise>,
    /** Nulo para días de rutinas de un solo día no atadas a un día de semana en particular. */
    @Serializable(with = DayOfWeekSerializer::class)
    val dayOfWeek: DayOfWeek? = null,
)

/**
 * Label a mostrar en la UI: combina el día de la semana con el nombre descriptivo del día
 * (ej. "Martes — Push"), evitando repetirlo si coinciden (ej. cuando `name` quedó autocompletado
 * con el label del día al crearlo) o si no hay `dayOfWeek` (rutinas de un solo día).
 */
fun RoutineDay.displayLabel(): String {
    val weekday = dayOfWeek?.toSpanishLabel()
    return when {
        weekday == null -> name
        name.isBlank() || name == weekday -> weekday
        else -> "$weekday — $name"
    }
}

@Serializable
data class Routine(
    val id: String,
    val name: String,
    val days: List<RoutineDay>,
    val isDefault: Boolean = false,
)
