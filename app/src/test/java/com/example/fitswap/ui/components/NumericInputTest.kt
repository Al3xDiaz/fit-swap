package com.example.fitswap.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NumericInputTest {

    private fun f(raw: String, int: Int = 3, dec: Int = 1) = NumericInput.filterInput(raw, int, dec)

    @Test fun `160 escrito paso a paso es aceptado y parseado`() {
        assertEquals("1", f("1")); assertEquals("16", f("16")); assertEquals("160", f("160"))
        assertEquals(1.0, NumericInput.parse("1")!!, 0.0)
        assertEquals(16.0, NumericInput.parse("16")!!, 0.0)
        assertEquals(160.0, NumericInput.parse("160")!!, 0.0)
    }

    @Test fun `borrar es valido y da null`() {
        assertEquals("", f(""))
        assertNull(NumericInput.parse(""))
    }

    @Test fun `punto final es un intermedio valido`() {
        assertEquals("16.", f("16."))
        assertEquals(16.0, NumericInput.parse("16.")!!, 0.0)
    }

    @Test fun `punto inicial y solo punto`() {
        assertEquals(".5", f(".5"))
        assertEquals(0.5, NumericInput.parse(".5")!!, 0.0)
        assertEquals(".", f("."))
        assertNull(NumericInput.parse("."))
    }

    @Test fun `coma decimal se normaliza a punto`() {
        assertEquals("16.5", f("16,5"))
        assertEquals(16.5, NumericInput.parse("16,5")!!, 0.0)
    }

    @Test fun `exceso de cifras enteras o decimales se rechaza`() {
        assertNull(f("1600"))
        assertNull(f("16.55"))
        assertEquals("16.5", f("16.5"))
        assertNull(f("100", int = 2, dec = 0))
        assertEquals("99", f("99", int = 2, dec = 0))
        assertNull(f("1.5", int = 3, dec = 0))
        assertNull(f("1.", int = 3, dec = 0))
    }

    @Test fun `signos letras espacios y doble separador se rechazan`() {
        assertNull(f("-5")); assertNull(f("+5")); assertNull(f("1a")); assertNull(f("1 6"))
        assertNull(f("1.2.3")); assertNull(f("1,2.3"))
    }

    @Test fun `format quita ceros y no usa notacion cientifica`() {
        assertEquals("160", NumericInput.format(160.0))
        assertEquals("62.5", NumericInput.format(62.5))
        assertEquals("0.5", NumericInput.format(0.5))
        assertEquals("1000000", NumericInput.format(1.0E6))
    }

    @Test fun `eco del valor escrito no pisa el texto`() {
        var pending = NumericInput.recordEmission(emptyList(), 1.0)
        pending = NumericInput.recordEmission(pending, 16.0)
        pending = NumericInput.recordEmission(pending, 160.0)
        // El usuario ya escribio "160" y llega tarde el eco de 1.0 y luego el de 16.0.
        val r1 = NumericInput.reconcile("160", 1.0, pending)
        assertFalse(r1.adoptExternal)
        val r2 = NumericInput.reconcile("160", 16.0, r1.pendingEchoes)
        assertFalse(r2.adoptExternal)
        val r3 = NumericInput.reconcile("160", 160.0, r2.pendingEchoes)
        assertFalse(r3.adoptExternal)
        assertTrue(r3.pendingEchoes.isEmpty())
    }

    @Test fun `intermedio 16 punto no se pisa cuando vuelve 16`() {
        val pending = NumericInput.recordEmission(emptyList(), 16.0)
        assertFalse(NumericInput.reconcile("16.", 16.0, pending).adoptExternal)
    }

    @Test fun `borrar y que el origen siga en null no pisa`() {
        assertFalse(NumericInput.reconcile("", null, emptyList()).adoptExternal)
        assertFalse(NumericInput.reconcile(".", null, emptyList()).adoptExternal)
    }

    @Test fun `cambio externo como importar respaldo si se adopta`() {
        val r = NumericInput.reconcile("160", 172.5, emptyList())
        assertTrue(r.adoptExternal)
        assertEquals("172.5", NumericInput.format(172.5))
    }

    @Test fun `cambio externo distinto de los ecos pendientes se adopta`() {
        val pending = NumericInput.recordEmission(emptyList(), 16.0)
        assertTrue(NumericInput.reconcile("16", 70.0, pending).adoptExternal)
    }

    @Test fun `externo a null cuando el campo tenia valor se adopta`() {
        assertTrue(NumericInput.reconcile("160", null, emptyList()).adoptExternal)
    }

    @Test fun `parseInt acepta solo enteros`() {
        assertEquals(12, NumericInput.parseInt("12"))
        assertNull(NumericInput.parseInt(""))
        assertNull(NumericInput.parseInt("1.5"))
    }
}
