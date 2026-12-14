package com.example.fitswap.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineSyncTest {

    @Test
    fun `solo se marcan para borrar los registros que ya no estan en el objetivo`() {
        val plan = RoutineSync.plan(
            existingDayIds = listOf("d1", "d2", "dx"),
            existingRoutineExerciseIds = listOf("d1-a", "d1-smith", "d2-b", "dx-z"),
            targetDayIds = listOf("d1", "d2"),
            targetRoutineExerciseIds = listOf("d1-a", "d1-bulgara", "d2-b"),
        )
        assertEquals(setOf("dx"), plan.staleDayIds)
        assertEquals(setOf("d1-smith", "dx-z"), plan.staleRoutineExerciseIds)
    }

    @Test
    fun `rutina identica al catalogo no borra nada`() {
        val plan = RoutineSync.plan(listOf("d1"), listOf("d1-a"), listOf("d1"), listOf("d1-a"))
        assertTrue(plan.isEmpty)
    }

    @Test
    fun `instalacion sin rutina previa no borra nada`() {
        val plan = RoutineSync.plan(emptyList(), emptyList(), listOf("d1"), listOf("d1-a"))
        assertTrue(plan.isEmpty)
    }
}
