package com.example.fitswap.ui.components

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AutoSaverTest {

    private class Harness(scope: TestScope, initial: Double? = null, var result: Boolean = true, val gate: Boolean = false) {
        val saved = mutableListOf<Double?>()
        val saver = AutoSaver<Double?>(
            scope = scope.backgroundScope,
            initial = initial,
            isValid = { it == null || it in 50.0..250.0 },
            requiresBlur = { it == null },
            save = { saved += it; result },
        )
    }

    /** advanceUntilIdle ignora las tareas del backgroundScope: se avanza el reloj virtual explícitamente. */
    private fun TestScope.settle() {
        advanceTimeBy(1_500)
        runCurrent()
    }

    @Test
    fun `no guarda en cada tecla y guarda una vez tras el debounce`() = runTest {
        val h = Harness(this)
        h.saver.onChange(150.0); advanceTimeBy(500)
        h.saver.onChange(160.0); advanceTimeBy(1_000)
        assertEquals(emptyList<Double?>(), h.saved)
        assertEquals(AutoSaveStatus.Pending, h.saver.status.value)
        advanceTimeBy(300); runCurrent()
        assertEquals(listOf<Double?>(160.0), h.saved)
        assertEquals(AutoSaveStatus.Saved, h.saver.status.value)
    }

    @Test
    fun `el icono Guardado se apaga a los 2 segundos`() = runTest {
        val h = Harness(this)
        h.saver.onChange(160.0); advanceTimeBy(1_201); runCurrent()
        assertEquals(AutoSaveStatus.Saved, h.saver.status.value)
        advanceTimeBy(1_900)
        assertEquals(AutoSaveStatus.Saved, h.saver.status.value)
        advanceTimeBy(200)
        assertEquals(AutoSaveStatus.Idle, h.saver.status.value)
    }

    @Test
    fun `perder el foco guarda de inmediato y el debounce no guarda otra vez`() = runTest {
        val h = Harness(this)
        h.saver.onFocusChanged(true)
        h.saver.onChange(170.0)
        h.saver.onFocusChanged(false); runCurrent()
        assertEquals(listOf<Double?>(170.0), h.saved)
        settle()
        assertEquals(listOf<Double?>(170.0), h.saved)
    }

    @Test
    fun `flush al salir guarda lo pendiente una sola vez`() = runTest {
        val h = Harness(this)
        h.saver.onChange(180.0)
        h.saver.flush(); h.saver.flush(); runCurrent()
        settle()
        assertEquals(listOf<Double?>(180.0), h.saved)
    }

    @Test
    fun `no guarda dos veces el mismo valor ni el ya guardado`() = runTest {
        val h = Harness(this, initial = 170.0)
        h.saver.onChange(170.0); settle()
        assertEquals(emptyList<Double?>(), h.saved)
        assertEquals(AutoSaveStatus.Idle, h.saver.status.value)
        h.saver.onChange(175.0); settle()
        h.saver.onChange(175.0); h.saver.flush(); settle()
        assertEquals(listOf<Double?>(175.0), h.saved)
    }

    @Test
    fun `valor fuera de rango o incompleto no se guarda y avisa`() = runTest {
        val h = Harness(this)
        h.saver.onFocusChanged(true)
        h.saver.onChange(1.0)
        assertEquals(AutoSaveStatus.Invalid, h.saver.status.value)
        settle(); h.saver.onFocusChanged(false); h.saver.flush(); settle()
        assertEquals(emptyList<Double?>(), h.saved)
        h.saver.onChange(300.0)
        assertEquals(AutoSaveStatus.Invalid, h.saver.status.value)
        h.saver.flush(); settle()
        assertEquals(emptyList<Double?>(), h.saved)
        h.saver.onChange(160.0)
        assertEquals(AutoSaveStatus.Pending, h.saver.status.value)
    }

    @Test
    fun `campo vacio no borra con el foco puesto aunque pase el debounce`() = runTest {
        val h = Harness(this, initial = 170.0)
        h.saver.onFocusChanged(true)
        h.saver.onChange(null)
        advanceTimeBy(5_000); runCurrent()
        assertEquals(emptyList<Double?>(), h.saved)
        h.saver.onFocusChanged(false); runCurrent()
        assertEquals(listOf<Double?>(null), h.saved)
    }

    @Test
    fun `campo vacio sin foco borra tras el debounce`() = runTest {
        val h = Harness(this, initial = 170.0)
        h.saver.onChange(null)
        advanceTimeBy(1_100); runCurrent()
        assertEquals(emptyList<Double?>(), h.saved)
        advanceTimeBy(200); runCurrent()
        assertEquals(listOf<Double?>(null), h.saved)
    }

    @Test
    fun `error de guardado muestra Error y el siguiente cambio reintenta`() = runTest {
        val h = Harness(this, result = false)
        h.saver.onChange(160.0); settle()
        assertEquals(AutoSaveStatus.Error, h.saver.status.value)
        h.result = true
        h.saver.onChange(161.0); advanceTimeBy(1_300); runCurrent()
        assertEquals(listOf<Double?>(160.0, 161.0), h.saved)
        assertEquals(AutoSaveStatus.Saved, h.saver.status.value)
    }

    @Test
    fun `tras un error el mismo valor se reintenta al perder el foco`() = runTest {
        val h = Harness(this, result = false)
        h.saver.onChange(160.0); settle()
        h.result = true
        h.saver.onFocusChanged(false); runCurrent()
        assertEquals(listOf<Double?>(160.0, 160.0), h.saved)
        assertEquals(AutoSaveStatus.Saved, h.saver.status.value)
    }

    @Test
    fun `una excepcion al guardar se trata como error`() = runTest {
        val saver = AutoSaver<Double?>(scope = backgroundScope, initial = null, save = { error("boom") })
        saver.onChange(160.0); advanceTimeBy(1_300); runCurrent()
        assertEquals(AutoSaveStatus.Error, saver.status.value)
    }

    @Test
    fun `syncExternal adopta el valor solo sin cambios en curso`() = runTest {
        val h = Harness(this)
        h.saver.syncExternal(170.0)
        h.saver.onChange(170.0); settle()
        assertEquals(emptyList<Double?>(), h.saved)
        h.saver.onChange(180.0)
        h.saver.syncExternal(170.0) // eco tardío mientras hay cambio pendiente: se ignora
        settle()
        assertEquals(listOf<Double?>(180.0), h.saved)
    }
}
