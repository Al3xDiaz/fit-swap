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
    fun `en fase muestra titulo n de N, tiempo restante y barra de la fase`() {
        val c = CardioNotificationContent.of(true, 60, schedule)
        assertEquals("Fase 1 de 3 · Calentamiento", c.title)
        assertTrue(c.text.startsWith("Quedan 04:00"))
        assertTrue(c.text.contains("Sigue: Exigente (4 min)"))
        assertEquals(300, c.phaseProgressMax)
        assertEquals(60, c.phaseProgress)
        assertEquals("04:00", c.shortCriticalText)
        assertFalse(c.chronometer)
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
        assertEquals("Fase 2 de 3 · Exigente", c.title)
        assertEquals(30, c.phaseProgress)
    }

    @Test
    fun `una sola fase no repite Fase 1 de 1`() {
        val c = CardioNotificationContent.of(true, 10, CardioPhasePlanner.buildSchedule(listOf(CardioPhase("easy", 30, 0))))
        assertEquals("Ritmo suave", c.title)
    }

    @Test
    fun `en pausa antepone el aviso y no usa cronometro`() {
        val c = CardioNotificationContent.of(false, 60, schedule)
        assertTrue(c.title.startsWith("En pausa · Fase 1 de 3"))
        assertTrue(c.paused)
    }

    @Test
    fun `cardio libre corriendo usa el cronometro del sistema sin texto corto fijo`() {
        val c = CardioNotificationContent.of(true, 125, emptyList())
        assertEquals("Cardio en curso", c.title)
        assertTrue(c.chronometer)
        assertEquals(125, c.elapsedSeconds)
        assertNull(c.shortCriticalText)
        assertEquals(0, c.phaseProgressMax)
        assertTrue(c.segments.isEmpty())
    }

    @Test
    fun `cardio libre en pausa muestra el tiempo congelado`() {
        val c = CardioNotificationContent.of(false, 125, emptyList())
        assertEquals("Cardio en pausa", c.title)
        assertFalse(c.chronometer)
        assertEquals("02:05", c.text)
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
        assertTrue(c.grace)
        assertFalse(c.chronometer)
    }
}
