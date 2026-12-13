package com.example.fitswap.data.local

import com.example.fitswap.data.local.entity.toDomain
import com.example.fitswap.data.local.entity.toEntity
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.ExerciseMechanics
import com.example.fitswap.domain.model.ExerciseType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseMechanicsMappingTest {

    private fun ex(m: ExerciseMechanics?) = Exercise("e", "E", "Pecho", "Barra", mechanics = m)

    @Test
    fun `mechanics hace ida y vuelta por la entidad como texto`() {
        assertEquals("compound", ex(ExerciseMechanics.COMPOUND).toEntity().mechanics)
        assertEquals("isolation", ex(ExerciseMechanics.ISOLATION).toEntity().mechanics)
        assertNull(ex(null).toEntity().mechanics)
        ExerciseMechanics.entries.forEach { assertEquals(it, ex(it).toEntity().toDomain().mechanics) }
        assertNull(ex(null).toEntity().toDomain().mechanics)
    }

    @Test
    fun `un valor desconocido o una fila antigua sin mechanics se leen como nulo`() {
        assertNull(ex(null).toEntity().copy(mechanics = "otra-cosa").toDomain().mechanics)
        assertNull(ex(null).toEntity().copy(mechanics = null).toDomain().mechanics)
    }

    @Test
    fun `fromCode ignora mayusculas y espacios`() {
        assertEquals(ExerciseMechanics.COMPOUND, ExerciseMechanics.fromCode(" Compound "))
        assertNull(ExerciseMechanics.fromCode(null))
        assertNull(ExerciseMechanics.fromCode(""))
    }

    @Test
    fun `el tipo de movilidad se guarda como texto sin cambiar el esquema`() {
        val m = Exercise("m", "M", "Movilidad", "Peso corporal", type = ExerciseType.MOBILITY)
        assertEquals(ExerciseType.MOBILITY, m.toEntity().toDomain().type)
        assertEquals(ExerciseType.MOBILITY, com.example.fitswap.data.local.entity.ExerciseTypeConverter().let {
            it.toExerciseType(it.fromExerciseType(ExerciseType.MOBILITY))
        })
    }
}
