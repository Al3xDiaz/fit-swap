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
        assertEquals("04:00", c.shortCriticalText)
        assertFalse(c.chronometer)
    }

    @Test
    fun `no hay lineas de total ni de siguiente`() {
        val c = CardioNotificationContent.of(true, 60, schedule)
        assertFalse(c.text.contains("Total") || c.text.contains("Sigue") || c.text.contains("Quedan"))
        assertFalse(c.title.contains("Total") || c.title.contains("Fase "))
    }

    @Test
    fun `cada etapa lleva su color de notificacion y el chip no pasa de 7 caracteres`() {
        val soft = CardioNotificationContent.of(true, 0, schedule).accentColor
        val hard = CardioNotificationContent.of(true, 300, schedule).accentColor
        val recovery = CardioNotificationContent.of(true, 540, schedule).accentColor
        assertEquals(0xFF0D47A1.toInt(), soft)
        assertEquals(0xFFBF360C.toInt(), hard)
        assertEquals(0xFF1B5E20.toInt(), recovery)
        listOf(0, 299, 300, 700).forEach {
            assertTrue((CardioNotificationContent.of(true, it, schedule).shortCriticalText ?: "").length <= 7)
        }
    }

    @Test
    fun `los segmentos son una por fase con su color y el progreso del bloque`() {
        val c = CardioNotificationContent.of(true, 330, schedule)
        assertEquals(listOf(300, 240, 180), c.segments.map { it.lengthSeconds })
        assertEquals(
            listOf(CardioNotificationContent.SOFT_COLOR, CardioNotificationContent.HARD_COLOR, CardioNotificationContent.RECOVERY_COLOR),
            c.segments.map { it.color },
        )
        assertEquals(330, c.blockProgress)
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
    fun `cardio libre corriendo usa el cronometro del sistema sin texto corto fijo`() {
        val c = CardioNotificationContent.of(true, 125, emptyList())
        assertEquals("Cardio", c.title)
        assertEquals("02:05", c.text)
        assertTrue(c.chronometer)
        assertEquals(125, c.elapsedSeconds)
        assertNull(c.shortCriticalText)
        assertEquals(0, c.phaseProgressMax)
        assertTrue(c.segments.isEmpty())
    }

    @Test
    fun `cardio libre en pausa muestra el tiempo congelado`() {
        val c = CardioNotificationContent.of(false, 125, emptyList())
        assertEquals("Cardio", c.title)
        assertFalse(c.chronometer)
        assertEquals("En pausa · 02:05", c.text)
        assertEquals("02:05", c.shortCriticalText)
    }

    @Test
    fun `bloque terminado`() {
        val c = CardioNotificationContent.of(true, 720, schedule)
        assertEquals("Bloque completado", c.title)
        assertEquals(720, c.blockProgress)
    }

    @Test
    fun `la gracia muestra Empieza en N s con su barra y solo Cancelar`() {
        val c = CardioNotificationContent.grace(3)
        assertEquals("Empieza en 3 s", c.text)
        assertEquals("3 s", c.shortCriticalText)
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
