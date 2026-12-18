package com.example.fitswap.domain.logic

import com.example.fitswap.domain.model.HistoryPoint
import com.example.fitswap.domain.model.PlannedSet
import com.example.fitswap.domain.model.SetType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SuggestedRepsTest {
    private val today = LocalDate.of(2026, 9, 10)

    private fun planned(type: SetType, reps: Int = 8) =
        PlannedSet(type = type, stageNumber = 1, totalInType = 1, plannedReps = reps, weightFactor = 1.0, restSeconds = 60)

    private fun point(id: String, ex: String, date: LocalDate, reps: Int, type: SetType = SetType.EFFECTIVE) =
        HistoryPoint(id = id, exerciseId = ex, date = date, type = type, reps = reps, weightKg = 10.0)

    @Test
    fun `primera vez usa las reps prescritas`() {
        assertEquals(8, SuggestedReps.resolve(planned(SetType.EFFECTIVE), null, null))
    }

    @Test
    fun `con historial previo usa la ultima efectiva`() {
        assertEquals(12, SuggestedReps.resolve(planned(SetType.EFFECTIVE), null, 12))
    }

    @Test
    fun `hoy gana sobre un dia anterior`() {
        assertEquals(10, SuggestedReps.resolve(planned(SetType.EFFECTIVE), 10, 12))
    }

    @Test
    fun `calentamiento y aproximacion ignoran el historial`() {
        assertEquals(8, SuggestedReps.resolve(planned(SetType.WARMUP), 10, 12))
        assertEquals(8, SuggestedReps.resolve(planned(SetType.APPROACH), 10, 12))
    }

    @Test
    fun `toma la ultima efectiva del dia previo mas reciente ignorando aproximacion y hoy`() {
        val points = listOf(
            point("a-1", "a", today.minusDays(7), 6),
            point("a-1", "a", today.minusDays(2), 9),
            point("a-2", "a", today.minusDays(2), 11),
            point("a-3", "a", today.minusDays(2), 5, SetType.APPROACH),
            point("a-1", "a", today, 15),
        )
        assertEquals(11, SuggestedReps.previousLastEffectiveReps(points, "a", today))
        assertEquals(15, SuggestedReps.todayLastEffectiveReps(points, "a", today))
    }

    @Test
    fun `una alternativa no mezcla historial con el ejercicio original`() {
        val points = listOf(
            point("orig-1", "orig", today.minusDays(1), 9),
            point("alt-1", "alt", today.minusDays(5), 14),
            point("alt-1", "alt", today, 13),
        )
        assertEquals(9, SuggestedReps.previousLastEffectiveReps(points, "orig", today))
        assertNull(SuggestedReps.todayLastEffectiveReps(points, "orig", today))
        assertEquals(14, SuggestedReps.previousLastEffectiveReps(points, "alt", today))
        assertNull(SuggestedReps.previousLastEffectiveReps(points, "otro", today))
    }

    @Test
    fun `el orden dentro del dia es el de registro, no el de la lista`() {
        val points = listOf(point("a-10", "a", today, 7), point("a-2", "a", today, 9))
        assertEquals(7, SuggestedReps.todayLastEffectiveReps(points, "a", today))
    }
}
