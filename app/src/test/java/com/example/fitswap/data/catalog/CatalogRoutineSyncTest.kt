package com.example.fitswap.data.catalog

import com.example.fitswap.data.local.entity.toDomain
import com.example.fitswap.data.local.entity.toEntities
import com.example.fitswap.domain.logic.RoutineSync
import com.example.fitswap.domain.model.ExerciseType
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * "Restablecer rutina PPL×2" (`RoomRoutineResetRepository`) aplica `data.routine.toEntities()` con
 * upsert y borra solo lo que [RoutineSync] marca como obsoleto. Con los JSON reales: una rutina
 * v4 instalada (sin movilidad) pasa a la v5 sin borrar nada, y los slots de movilidad llegan con
 * su dosis y orden.
 */
class CatalogRoutineSyncTest {

    private val dir = File("src/main/assets/catalog")
    private fun read(name: String) = File(dir, name).readText(Charsets.UTF_8)

    private val data = CatalogParser.parse(
        CatalogParser.parseVersion(read("catalog-version.json")),
        read("muscles.json"), read("exercises.json"), read("routine-ppl-x2.json"),
    )
    private val entities = data.routine.toEntities()

    @Test
    fun `instalacion v4 sin movilidad no pierde slots al aplicar la rutina v5`() {
        val (_, days, slots) = entities
        val mobilityIds = slots.filter { slot ->
            data.routine.days.flatMap { it.exercises }.first { it.id == slot.id }.exercise.type == ExerciseType.MOBILITY
        }.map { it.id }
        assertEquals(2 * 4 + 4 * 3, mobilityIds.size)

        val installedV4 = slots.map { it.id } - mobilityIds.toSet()
        val plan = RoutineSync.plan(days.map { it.id }, installedV4, days.map { it.id }, slots.map { it.id })

        assertTrue("no debe borrar nada", plan.isEmpty)
    }

    @Test
    fun `los slots de movilidad se escriben con dosis y orden entre el calentamiento y la fuerza`() {
        val (_, days, slots) = entities
        days.forEach { day ->
            val ofDay = slots.filter { it.dayId == day.id }.sortedBy { it.orderIndex }
            assertEquals((0 until ofDay.size).toList(), ofDay.map { it.orderIndex })
            val domain = data.routine.days.first { it.id == day.id }.exercises
            assertEquals(domain.map { it.id }, ofDay.map { it.id })
            val mobility = ofDay.filter { s -> domain.first { it.id == s.id }.exercise.type == ExerciseType.MOBILITY }
            mobility.forEach { s ->
                assertTrue(s.effectiveRepsLabel.isNotBlank())
                assertEquals(null, s.repsMin)
                assertEquals(null, s.cardioPhases)
                // Se reconstruye igual desde la fila (lo que lee la app tras el reset).
                val re = s.toDomain(domain.first { it.id == s.id }.exercise)
                assertEquals(s.effectiveRepsLabel, re.effectiveRepsLabel)
            }
            assertEquals(1, ofDay.indexOf(mobility.first()))
        }
    }
}
