package com.example.fitswap.domain.logic

import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.RoutineExercise
import com.example.fitswap.domain.model.WarmupStage
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetPlannerWarmupTest {

    private fun structured(warmups: List<WarmupStage>) = RoutineExercise(
        id = "r", exercise = Exercise("e", "E", "Pecho", "Mancuernas"),
        approachSets = 0, effectiveSets = 3, effectiveRepsLabel = "6–10", restLabel = "2 min",
        repsMin = 6, repsMax = 10, restSeconds = 120, warmupStages = warmups,
    )

    private fun legacy(approachSets: Int) = RoutineExercise(
        id = "r", exercise = Exercise("e", "E", "Pecho", "Mancuernas"),
        approachSets = approachSets, effectiveSets = 3, effectiveRepsLabel = "8", restLabel = "90 s",
    )

    @Test
    fun `plan sin calentamiento ni aproximacion`() {
        assertFalse(SetPlanner.hasWarmupOrApproach(SetPlanner.buildPlan(structured(emptyList()))))
    }

    @Test
    fun `plan solo con calentamiento`() {
        assertTrue(SetPlanner.hasWarmupOrApproach(SetPlanner.buildPlan(structured(listOf(WarmupStage(8, 50))))))
    }

    @Test
    fun `plan solo con aproximacion`() {
        val plan = SetPlanner.buildPlan(legacy(1)).filterNot { it.type == com.example.fitswap.domain.model.SetType.WARMUP }
        assertTrue(plan.any { it.type == com.example.fitswap.domain.model.SetType.APPROACH })
        assertTrue(SetPlanner.hasWarmupOrApproach(plan))
    }

    @Test
    fun `esquema heredado siempre tiene calentamiento`() {
        assertTrue(SetPlanner.hasWarmupOrApproach(SetPlanner.buildPlan(legacy(0))))
    }

    @Test
    fun `plan vacio no tiene calentamiento`() {
        assertFalse(SetPlanner.hasWarmupOrApproach(emptyList()))
    }
}

class LoggedSetEditingTest {
    @Test
    fun `valida reps y peso con sus limites`() {
        assertTrue(LoggedSetEditing.isValid(1, 0.0))
        assertTrue(LoggedSetEditing.isValid(99, 999.9))
        assertFalse(LoggedSetEditing.isValid(0, 10.0))
        assertFalse(LoggedSetEditing.isValid(100, 10.0))
        assertFalse(LoggedSetEditing.isValid(null, 10.0))
        assertFalse(LoggedSetEditing.isValid(5, null))
        assertFalse(LoggedSetEditing.isValid(5, -1.0))
        assertFalse(LoggedSetEditing.isValid(5, 1000.0))
    }
}
