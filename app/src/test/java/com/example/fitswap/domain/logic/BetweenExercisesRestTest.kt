package com.example.fitswap.domain.logic

import com.example.fitswap.domain.model.ExerciseMechanics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BetweenExercisesRestTest {

    @Test
    fun `compuesto descansa 180 s y aislamiento 120 s`() {
        assertEquals(180, BetweenExercisesRest.secondsFor(ExerciseMechanics.COMPOUND))
        assertEquals(120, BetweenExercisesRest.secondsFor(ExerciseMechanics.ISOLATION))
    }

    @Test
    fun `sin mecanica conocida se usa el valor por defecto de 180 s`() {
        assertEquals(180, BetweenExercisesRest.secondsFor(null))
        assertEquals(BetweenExercisesRest.DEFAULT_SECONDS, BetweenExercisesRest.secondsFor(null))
    }

    @Test
    fun `el descanso entre ejercicios es mayor que el habitual entre series y el paso es 30 s`() {
        assertTrue(BetweenExercisesRest.ISOLATION_SECONDS >= 90)
        assertEquals(30, BetweenExercisesRest.EXTEND_STEP_SECONDS)
    }
}
