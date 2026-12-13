package com.example.fitswap.domain.logic

/** Mecánica de un ejercicio según el catálogo (`mechanics` en `exercises.json`). */
enum class ExerciseMechanics { COMPOUND, ISOLATION }

/**
 * Descanso propuesto entre EJERCICIOS (distinto del descanso entre series, que viene del plan).
 * Recomendación para hipertrofia: 2–3 min entre series de compuestos y ~1–2 min en aislamiento;
 * entre ejercicios se parte de un valor algo mayor porque hay que cambiar de máquina/carga.
 */
object BetweenExercisesRest {
    const val COMPOUND_SECONDS = 180
    const val ISOLATION_SECONDS = 120
    const val DEFAULT_SECONDS = COMPOUND_SECONDS

    /** Paso del botón "+30 s". */
    const val EXTEND_STEP_SECONDS = 30

    /** Sin mecánica conocida (hoy `Exercise` aún no la expone) se usa [DEFAULT_SECONDS]. */
    fun secondsFor(mechanics: ExerciseMechanics?): Int = when (mechanics) {
        ExerciseMechanics.ISOLATION -> ISOLATION_SECONDS
        ExerciseMechanics.COMPOUND, null -> COMPOUND_SECONDS
    }
}
