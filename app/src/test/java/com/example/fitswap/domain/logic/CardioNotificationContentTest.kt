package com.example.fitswap.domain.logic

import com.example.fitswap.domain.model.CardioPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardioNotificationContentTest {

    private val schedule = CardioPhasePlanner.buildSchedule(
        listOf(CardioPhase("warmup", 5, 0), CardioPhase("high", 4, 0), CardioPhase("recovery", 3, 0)),
    )

    @Test
    fun `en fase el titulo es etapa e indice y el cuerpo solo el tiempo restante`() {
        val c = CardioNotificationContent.of(true, 60, schedule)
        assertEquals("Calentamiento · 1/3", c.title)
        assertEquals("04:00", c.text)
        assertEquals(300, c.phaseProgressMax)
        assertEquals(60, c.phaseProgress)
        assertFalse(c.chronometer)
    }

    @Test
    fun `no hay lineas de total ni de siguiente`() {
        val c = CardioNotificationContent.of(true, 60, schedule)
        assertFalse(c.text.contains("Total") || c.text.contains("Sigue") || c.text.contains("Quedan"))
        assertFalse(c.title.contains("Total") || c.title.contains("Fase "))
    }

    @Test
    fun `cada etapa lleva su color de notificacion `() {
        val soft = CardioNotificationContent.of(true, 0, schedule).accentColor
        val hard = CardioNotificationContent.of(true, 300, schedule).accentColor
        val recovery = CardioNotificationContent.of(true, 540, schedule).accentColor
        assertEquals(0xFF0D47A1.toInt(), soft)
        assertEquals(0xFFBF360C.toInt(), hard)
        assertEquals(0xFF1B5E20.toInt(), recovery)
    }

    @Test
    fun `segunda fase muestra su indice y progreso de fase`() {
        val c = CardioNotificationContent.of(true, 330, schedule)
        assertEquals("Exigente · 2/3", c.title)
        assertEquals(30, c.phaseProgress)
    }

    @Test
    fun `una sola fase no repite Fase 1 de 1`() {
        val c = CardioNotificationContent.of(true, 10, CardioPhasePlanner.buildSchedule(listOf(CardioPhase("easy", 30, 0))))
        assertEquals("Ritmo suave", c.title)
        assertEquals("29:50", c.text)
    }

    @Test
    fun `en pausa antepone el aviso y no usa cronometro`() {
        val c = CardioNotificationContent.of(false, 60, schedule)
        assertEquals("Calentamiento · 1/3", c.title)
        assertEquals("En pausa · 04:00", c.text)
        assertNull(c.accentColor)
        assertTrue(c.paused)
    }

    @Test
    fun `cardio libre corriendo usa el cronometro del sistema`() {
        val c = CardioNotificationContent.of(true, 125, emptyList())
        assertEquals("Cardio", c.title)
        assertEquals("02:05", c.text)
        assertTrue(c.chronometer)
        assertEquals(125, c.elapsedSeconds)
        assertEquals(0, c.phaseProgressMax)
    }

    @Test
    fun `cardio libre en pausa muestra el tiempo congelado`() {
        val c = CardioNotificationContent.of(false, 125, emptyList())
        assertEquals("Cardio", c.title)
        assertFalse(c.chronometer)
        assertEquals("En pausa · 02:05", c.text)
    }

    @Test
    fun `bloque terminado`() {
        val c = CardioNotificationContent.of(true, 720, schedule)
        assertEquals("Bloque completado", c.title)
    }

    @Test
    fun `la gracia muestra Empieza en N s con su barra y solo Cancelar`() {
        val c = CardioNotificationContent.grace(3)
        assertEquals("Empieza en 3 s", c.text)
        assertEquals(5, c.phaseProgressMax)
        assertEquals(2, c.phaseProgress)
        assertEquals("Prepárate", c.title)
        assertNull(c.accentColor)
        assertTrue(c.grace)
        assertFalse(c.chronometer)
    }

    @Test
    fun `la gracia usa el total configurado para la barra`() {
        val c = CardioNotificationContent.grace(8, total = 10)
        assertEquals(10, c.phaseProgressMax)
        assertEquals(2, c.phaseProgress)
    }
}
