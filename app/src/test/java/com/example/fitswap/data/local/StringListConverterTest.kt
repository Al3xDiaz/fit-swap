package com.example.fitswap.data.local

import com.example.fitswap.data.local.entity.StringListConverter
import org.junit.Assert.assertEquals
import org.junit.Test

class StringListConverterTest {
    private val converter = StringListConverter()

    private fun roundTrip(list: List<String>) = converter.toList(converter.fromList(list))

    @Test
    fun `lista vacia se guarda como cadena vacia y vuelve vacia`() {
        assertEquals("", converter.fromList(emptyList()))
        assertEquals(emptyList<String>(), converter.toList(""))
    }

    @Test
    fun `valores simples hacen ida y vuelta`() {
        assertEquals(listOf("pecho", "triceps"), roundTrip(listOf("pecho", "triceps")))
    }

    @Test
    fun `valores con comas no se rompen`() {
        val list = listOf("press, banca", "a,b,c", "normal")
        assertEquals(list, roundTrip(list))
    }

    @Test
    fun `valores con comillas corchetes y unicode hacen ida y vuelta`() {
        val list = listOf("\"citado\"", "[corchetes]", "ñandú ✓")
        assertEquals(list, roundTrip(list))
    }

    @Test
    fun `lee el formato antiguo separado por comas`() {
        assertEquals(listOf("pecho", "triceps"), converter.toList("pecho,triceps"))
        assertEquals(listOf("solo"), converter.toList("solo"))
    }

    @Test
    fun `un valor antiguo que empieza con corchete pero no es JSON se lee como CSV`() {
        assertEquals(listOf("[raro", "otro"), converter.toList("[raro,otro"))
    }
}
