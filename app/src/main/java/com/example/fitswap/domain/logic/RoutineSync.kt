package com.example.fitswap.domain.logic

/**
 * Registros de rutina que sobran respecto de la rutina objetivo (catálogo): los que existen en la
 * base pero no en el objetivo. Todo lo demás se **actualiza en el lugar** (upsert), nunca se borra y
 * reinserta, porque `logged_sets` cuelga de `routine_exercises` con `ON DELETE CASCADE`.
 */
data class RoutineSyncPlan(
    val staleDayIds: Set<String>,
    val staleRoutineExerciseIds: Set<String>,
) {
    val isEmpty: Boolean get() = staleDayIds.isEmpty() && staleRoutineExerciseIds.isEmpty()
}

object RoutineSync {
    /**
     * @param existingDayIds días hoy en la base que pertenecen a la rutina
     * @param existingRoutineExerciseIds ejercicios de rutina hoy en la base (de esos días)
     * @param targetDayIds días de la rutina del catálogo
     * @param targetRoutineExerciseIds ejercicios de rutina del catálogo
     */
    fun plan(
        existingDayIds: Collection<String>,
        existingRoutineExerciseIds: Collection<String>,
        targetDayIds: Collection<String>,
        targetRoutineExerciseIds: Collection<String>,
    ): RoutineSyncPlan = RoutineSyncPlan(
        staleDayIds = existingDayIds.toSet() - targetDayIds.toSet(),
        staleRoutineExerciseIds = existingRoutineExerciseIds.toSet() - targetRoutineExerciseIds.toSet(),
    )
}
