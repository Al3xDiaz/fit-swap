package com.example.fitswap.data.repository

/** Resultado de reaplicar la rutina del catálogo. */
data class RoutineResetResult(val removedSlots: Int, val removedDays: Int)

/**
 * Reaplica la rutina PPL x2 del catálogo sobre una instalación existente (opción de depuración).
 * No toca historial, cardio, notas, mediciones ni progresión: actualiza en el lugar los registros
 * de rutina que siguen existiendo y solo borra los que ya no están en el catálogo.
 */
interface RoutineResetRepository {
    suspend fun resetCatalogRoutine(): RoutineResetResult
}
