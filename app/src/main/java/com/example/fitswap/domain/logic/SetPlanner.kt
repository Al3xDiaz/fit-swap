package com.example.fitswap.domain.logic

import com.example.fitswap.domain.model.PlannedSet
import com.example.fitswap.domain.model.RoutineExercise
import com.example.fitswap.domain.model.SetType

/**
 * Convierte el esquema de series de un [RoutineExercise] en una lista lineal y ordenada de
 * [PlannedSet]. Hay dos caminos:
 *
 * - **Esquema estructurado** (catálogo nuevo, [RoutineExercise.hasStructuredScheme]): las series de
 *   calentamiento salen de [RoutineExercise.warmupStages] (cada una con sus reps y su % del peso de
 *   trabajo; sin etapas = sin calentamiento), las efectivas usan el rango de reps
 *   ([RoutineExercise.repsMin]–[RoutineExercise.repsMax]), el RIR objetivo y el descanso propio del
 *   ejercicio. Cuando hay `lastSetRir` la última serie efectiva se marca al fallo.
 * - **Esquema heredado** (rutinas viejas y creadas por el usuario): 1 serie de calentamiento fija,
 *   luego las de aproximación y las efectivas, interpretando las etiquetas de texto.
 *
 * Los pesos se expresan como factor del "peso efectivo" (ver [suggestedEffectiveWeight]) y no como
 * kg absolutos, para que editar el peso efectivo en vivo recalcule la sugerencia de la etapa actual
 * sin tocar las etapas ya registradas.
 */
object SetPlanner {

    const val DEFAULT_REST_SECONDS = 90

    private const val DEFAULT_EFFECTIVE_WEIGHT_KG = 1.0
    private const val WARMUP_WEIGHT_FACTOR = 0.5
    private const val DEFAULT_APPROACH_WEIGHT_FACTOR = 0.6
    private const val DEFAULT_REPS = 10

    private val firstNumberRegex = Regex("\\d+")

    /** Peso efectivo sugerido: el último registrado para el ejercicio, o 1 kg si no hay historial. */
    fun suggestedEffectiveWeight(lastLoggedWeightKg: Double?): Double =
        lastLoggedWeightKg ?: DEFAULT_EFFECTIVE_WEIGHT_KG

    /** Paso de redondeo de los pesos derivados (calentamiento/aproximación): discos de 1,25 kg. */
    const val WEIGHT_STEP_KG = 2.5

    /**
     * Redondea un peso derivado al múltiplo de [step] más cercano (nunca menos de un paso: una
     * barra o mancuerna vacía no es un calentamiento útil). El peso de trabajo que escribe el
     * usuario no se redondea: esto es solo para lo que calcula la app.
     */
    fun roundToIncrement(kg: Double, step: Double = WEIGHT_STEP_KG): Double =
        if (kg <= 0.0) 0.0 else (Math.round(kg / step) * step).coerceAtLeast(step)

    /**
     * El peso de trabajo solo hace falta como base de cálculo si el plan tiene alguna serie de
     * calentamiento o aproximación; sin ellas el peso se escribe directo en la serie efectiva.
     */
    fun hasWarmupOrApproach(plan: List<PlannedSet>): Boolean =
        plan.any { it.type == SetType.WARMUP || it.type == SetType.APPROACH }

    /**
     * [restSeconds] es el descanso global de Configuraciones; en el esquema estructurado el
     * descanso propio del ejercicio ([RoutineExercise.restSeconds]) tiene prioridad.
     */
    fun buildPlan(routineExercise: RoutineExercise, restSeconds: Int = DEFAULT_REST_SECONDS): List<PlannedSet> =
        if (routineExercise.hasStructuredScheme) buildStructuredPlan(routineExercise, restSeconds)
        else buildLegacyPlan(routineExercise, restSeconds)

    private fun buildStructuredPlan(routineExercise: RoutineExercise, globalRestSeconds: Int): List<PlannedSet> {
        val rest = routineExercise.restSeconds ?: globalRestSeconds
        val repsMin = routineExercise.repsMin ?: DEFAULT_REPS
        val repsMax = routineExercise.repsMax ?: repsMin
        val stages = routineExercise.warmupStages
        val warmups = stages.mapIndexed { index, stage ->
            PlannedSet(
                type = SetType.WARMUP,
                stageNumber = index + 1,
                totalInType = stages.size,
                plannedReps = stage.reps,
                weightFactor = stage.pctWorking / 100.0,
                restSeconds = rest,
            )
        }
        val total = routineExercise.effectiveSets
        val effective = (1..total).map { stageNumber ->
            PlannedSet(
                type = SetType.EFFECTIVE,
                stageNumber = stageNumber,
                totalInType = total,
                plannedReps = repsMin,
                weightFactor = 1.0,
                restSeconds = rest,
                repsMax = repsMax,
                rirMin = routineExercise.rirMin,
                rirMax = routineExercise.rirMax,
                isLastSetToFailure = stageNumber == total && routineExercise.lastSetRir == 0,
            )
        }
        return warmups + effective
    }

    private fun buildLegacyPlan(routineExercise: RoutineExercise, restSeconds: Int): List<PlannedSet> {
        val approachWeightFactor = parseApproachWeightFactor(routineExercise.approachGuideline)
        val effectiveReps = parseReps(routineExercise.effectiveRepsLabel)
        val approachReps = routineExercise.approachGuideline?.let(::parseReps) ?: effectiveReps

        val warmup = PlannedSet(
            type = SetType.WARMUP,
            stageNumber = 1,
            totalInType = 1,
            plannedReps = DEFAULT_REPS,
            weightFactor = WARMUP_WEIGHT_FACTOR,
            restSeconds = restSeconds,
        )
        val approach = (1..routineExercise.approachSets).map { stageNumber ->
            PlannedSet(
                type = SetType.APPROACH,
                stageNumber = stageNumber,
                totalInType = routineExercise.approachSets,
                plannedReps = approachReps,
                weightFactor = approachWeightFactor,
                restSeconds = restSeconds,
            )
        }
        val effective = (1..routineExercise.effectiveSets).map { stageNumber ->
            PlannedSet(
                type = SetType.EFFECTIVE,
                stageNumber = stageNumber,
                totalInType = routineExercise.effectiveSets,
                plannedReps = effectiveReps,
                weightFactor = 1.0,
                restSeconds = restSeconds,
            )
        }
        return listOf(warmup) + approach + effective
    }

    internal fun parseReps(label: String): Int =
        firstNumberRegex.find(label)?.value?.toIntOrNull() ?: DEFAULT_REPS

    internal fun parseApproachWeightFactor(guideline: String?): Double =
        guideline
            ?.let { firstNumberRegex.find(it)?.value?.toIntOrNull() }
            ?.let { percentage -> percentage / 100.0 }
            ?: DEFAULT_APPROACH_WEIGHT_FACTOR
}
