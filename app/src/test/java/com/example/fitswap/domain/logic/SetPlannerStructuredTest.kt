package com.example.fitswap.domain.logic

import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.RoutineExercise
import com.example.fitswap.domain.model.SetType
import com.example.fitswap.domain.model.WarmupStage
import org.junit.Test

private fun assertTrue(cond: Boolean, message: String = "") = org.junit.Assert.assertTrue(message, cond)
private fun assertFalse(cond: Boolean, message: String = "") = org.junit.Assert.assertFalse(message, cond)
private fun <T> assertEquals(expected: T, actual: T, message: String = "") = org.junit.Assert.assertEquals(message, expected, actual)

class SetPlannerStructuredTest {

    private fun structured(
        sets: Int = 4,
        warmups: List<WarmupStage> = listOf(WarmupStage(8, 50), WarmupStage(4, 75)),
        rest: Int? = 150,
        lastSetRir: Int? = null,
    ) = RoutineExercise(
        id = "r", exercise = Exercise("e", "E", "Pecho", "Mancuernas"),
        approachSets = warmups.size, effectiveSets = sets, effectiveRepsLabel = "6–10", restLabel = "2,5 min",
        repsMin = 6, repsMax = 10, rirMin = 1, rirMax = 2, lastSetRir = lastSetRir,
        restSeconds = rest, warmupStages = warmups,
    )

    @Test
    fun `warmups come from the stages with their own percentage and reps`() {
        val plan = SetPlanner.buildPlan(structured())
        val warmups = plan.filter { it.type == SetType.WARMUP }
        assertEquals(listOf(8, 4), warmups.map { it.plannedReps })
        assertEquals(listOf(0.5, 0.75), warmups.map { it.weightFactor })
        assertEquals(listOf(1, 2), warmups.map { it.stageNumber })
        assertTrue(plan.none { it.type == SetType.APPROACH })
    }

    @Test
    fun `no stages means no warmup at all`() {
        val plan = SetPlanner.buildPlan(structured(warmups = emptyList()))
        assertEquals(4, plan.size)
        assertTrue(plan.all { it.type == SetType.EFFECTIVE })
    }

    @Test
    fun `effective sets carry the rep range, rir and the exercise rest`() {
        val plan = SetPlanner.buildPlan(structured(), restSeconds = 90)
        val effective = plan.filter { it.type == SetType.EFFECTIVE }
        assertEquals(4, effective.size)
        effective.forEach {
            assertEquals(6, it.plannedReps); assertEquals(10, it.repsMax)
            assertEquals(1, it.rirMin); assertEquals(2, it.rirMax)
            assertEquals(150, it.restSeconds)
        }
    }

    @Test
    fun `falls back to the global rest when the exercise has none`() {
        val plan = SetPlanner.buildPlan(structured(rest = null), restSeconds = 75)
        assertTrue(plan.all { it.restSeconds == 75 })
    }

    @Test
    fun `only the last effective set is to failure when lastSetRir is 0`() {
        val effective = SetPlanner.buildPlan(structured(lastSetRir = 0)).filter { it.type == SetType.EFFECTIVE }
        assertEquals(listOf(false, false, false, true), effective.map { it.isLastSetToFailure })
        val none = SetPlanner.buildPlan(structured()).filter { it.type == SetType.EFFECTIVE }
        assertFalse(none.any { it.isLastSetToFailure })
    }

    @Test
    fun `legacy exercises keep the old plan`() {
        val legacy = RoutineExercise("r", Exercise("e", "E", "Pecho", "Barra"), 2, 3, "8-12", "60% x 10", "90 s")
        val plan = SetPlanner.buildPlan(legacy, 90)
        assertEquals(1 + 2 + 3, plan.size)
        assertEquals(SetType.WARMUP, plan.first().type)
        assertEquals(0.6, plan[1].weightFactor)
    }
}

class SetPlannerRoundingTest {
    @Test
    fun `rounds derived weights to 2_5 kg steps with a one step minimum`() {
        assertEquals(32.5, SetPlanner.roundToIncrement(31.25))
        assertEquals(30.0, SetPlanner.roundToIncrement(30.9))
        assertEquals(2.5, SetPlanner.roundToIncrement(0.5))
        assertEquals(0.0, SetPlanner.roundToIncrement(0.0))
        assertEquals(10.0, SetPlanner.roundToIncrement(9.0, step = 5.0))
    }
}
