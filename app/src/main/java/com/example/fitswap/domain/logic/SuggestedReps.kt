package com.example.fitswap.domain.logic

import com.example.fitswap.domain.model.HistoryPoint
import com.example.fitswap.domain.model.PlannedSet
import com.example.fitswap.domain.model.SetType
import java.time.LocalDate

/**
 * Reps sugeridas al iniciar una serie. Solo cambia el valor inicial del campo: el plan
 * ([PlannedSet.plannedReps], objetivo, progresión) no se toca.
 */
object SuggestedReps {

    /**
     * Series efectivas: reps de la última efectiva de hoy; si no hay, las de la última efectiva
     * del día previo más reciente; si no hay nada, las prescritas. Calentamiento y aproximación
     * conservan siempre las reps de su etapa.
     */
    fun resolve(current: PlannedSet, todayLastEffectiveReps: Int?, previousLastEffectiveReps: Int?): Int =
        if (current.type == SetType.EFFECTIVE) {
            todayLastEffectiveReps ?: previousLastEffectiveReps ?: current.plannedReps
        } else {
            current.plannedReps
        }

    /** Reps de la última serie efectiva de [exerciseId] registrada en [today] (orden de registro). */
    fun todayLastEffectiveReps(points: List<HistoryPoint>, exerciseId: String, today: LocalDate): Int? =
        points.asSequence()
            .filter { it.exerciseId == exerciseId && it.type == SetType.EFFECTIVE && it.date == today }
            .sortedBy { LoggedSetEditing.sequenceOf(it.id) }
            .lastOrNull()?.reps

    /** Reps de la última efectiva de [exerciseId] en el día anterior a [today] más reciente. */
    fun previousLastEffectiveReps(points: List<HistoryPoint>, exerciseId: String, today: LocalDate): Int? {
        val effective = points.filter { it.exerciseId == exerciseId && it.type == SetType.EFFECTIVE && it.date < today }
        val lastDate = effective.maxOfOrNull { it.date } ?: return null
        return effective.filter { it.date == lastDate }
            .sortedBy { LoggedSetEditing.sequenceOf(it.id) }
            .last().reps
    }
}
