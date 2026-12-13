package com.example.fitswap.domain.logic

import com.example.fitswap.domain.model.CardioPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardioPhasePlannerTest {

    private val treadmill = listOf(
        CardioPhase("easy", 5, 3),
        CardioPhase("high", 4, 8),
        CardioPhase("recovery", 3, 4),
        CardioPhase("high", 4, 8),
        CardioPhase("recovery", 3, 4),
    )
    private val schedule = CardioPhasePlanner.buildSchedule(treadmill)

    @Test
    fun `la agenda de la cinta suma 19 minutos con inicios acumulados`() {
        assertEquals(5, schedule.size)
        assertEquals(listOf(0, 300, 540, 720, 960), schedule.map { it.startSecond })
        assertEquals(19 * 60, schedule.last().endSecond)
        assertTrue(schedule.last().isLast)
        assertFalse(schedule.first().isLast)
    }

    @Test
    fun `statusAt da fase actual, siguiente y restante`() {
        val s = CardioPhasePlanner.statusAt(schedule, 100)!!
        assertEquals("Ritmo suave", s.current.name)
        assertEquals(200, s.remainingSeconds)
        assertEquals("Exigente", s.next!!.name)
    }

    @Test
    fun `en el limite exacto ya esta en la fase siguiente`() {
        val s = CardioPhasePlanner.statusAt(schedule, 300)!!
        assertEquals("Exigente", s.current.name)
        assertEquals(240, s.remainingSeconds)
        assertEquals("Recuperación", s.next!!.name)
    }

    @Test
    fun `la ultima fase no tiene siguiente y termina el bloque a los 19 min`() {
        val last = CardioPhasePlanner.statusAt(schedule, 1000)!!
        assertNull(last.next)
        assertEquals("Descanso antes de terminar", last.current.hint)
        assertNull(CardioPhasePlanner.statusAt(schedule, 1140))
        assertTrue(CardioPhasePlanner.isFinished(schedule, 1140))
        assertFalse(CardioPhasePlanner.isFinished(schedule, 1139))
    }

    @Test
    fun `changesBetween detecta cada final de fase una sola vez`() {
        assertTrue(CardioPhasePlanner.changesBetween(schedule, 298, 299).isEmpty())
        val c = CardioPhasePlanner.changesBetween(schedule, 299, 300).single()
        assertEquals("Ritmo suave", c.finished.name)
        assertEquals("Exigente", c.next!!.name)
        // El mismo tramo ya consumido no repite el aviso.
        assertTrue(CardioPhasePlanner.changesBetween(schedule, 300, 301).isEmpty())
    }

    @Test
    fun `si se salta varias fases devuelve todas en orden`() {
        val changes = CardioPhasePlanner.changesBetween(schedule, 290, 560)
        assertEquals(listOf(0, 1), changes.map { it.finished.index })
    }

    @Test
    fun `el final del bloque genera aviso sin siguiente`() {
        val c = CardioPhasePlanner.changesBetween(schedule, 1139, 1140).single()
        assertNull(c.next)
        assertEquals("¡Cardio terminado!", CardioPhasePlanner.alertText(c).first)
    }

    @Test
    fun `calentamiento de remo de un solo bloque avisa a los 5 minutos`() {
        val warmup = CardioPhasePlanner.buildSchedule(listOf(CardioPhase("warmup", 5, 3)))
        assertTrue(CardioPhasePlanner.changesBetween(warmup, 0, 299).isEmpty())
        val c = CardioPhasePlanner.changesBetween(warmup, 299, 300).single()
        assertEquals("¡Calentamiento terminado!", CardioPhasePlanner.alertText(c).first)
    }

    @Test
    fun `textos de aviso entre fases nombran la siguiente con su duracion`() {
        val c = CardioPhasePlanner.changesBetween(schedule, 539, 540).single()
        val (title, text) = CardioPhasePlanner.alertText(c)
        assertEquals("Ahora: Recuperación (3 min)", title)
        assertTrue(text.contains("exigente"))
    }

    @Test
    fun `agenda vacia o fases sin minutos no produce estado ni cambios`() {
        assertTrue(CardioPhasePlanner.buildSchedule(emptyList()).isEmpty())
        assertTrue(CardioPhasePlanner.buildSchedule(listOf(CardioPhase("easy", 0, 3))).isEmpty())
        assertNull(CardioPhasePlanner.statusAt(emptyList(), 10))
        assertFalse(CardioPhasePlanner.isFinished(emptyList(), 10))
    }

    @Test
    fun `durationLabel formatea minutos y segundos`() {
        assertEquals("5 min", CardioPhasePlanner.durationLabel(300))
        assertEquals("1 min 30 s", CardioPhasePlanner.durationLabel(90))
        assertEquals("45 s", CardioPhasePlanner.durationLabel(45))
    }

    @Test
    fun `con fases nunca hay recordatorio de 10 minutos`() {
        for (t in 1..schedule.last().endSecond) {
            assertFalse("t=$t", CardioPhasePlanner.milestoneReached(schedule, t - 1, t))
        }
    }

    @Test
    fun `sin fases hay recordatorio solo al cruzar cada 10 minutos`() {
        val linear = CardioPhasePlanner.buildSchedule(emptyList())
        val hits = (1..1800).filter { CardioPhasePlanner.milestoneReached(linear, it - 1, it) }
        assertEquals(listOf(600, 1200, 1800), hits)
    }

    @Test
    fun `el modo intervalos avisa en cada cambio de fase`() {
        val changes = (1..schedule.last().endSecond).filter { CardioPhasePlanner.changesBetween(schedule, it - 1, it).isNotEmpty() }
        assertEquals(listOf(300, 540, 720, 960, 1140), changes)
    }
}
