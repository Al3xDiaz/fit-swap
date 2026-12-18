package com.example.fitswap.domain.logic

import com.example.fitswap.domain.model.CardioPhase
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardioPhaseDisplayTest {

    private val intervals = CardioPhasePlanner.buildSchedule(
        listOf(
            CardioPhase("easy", 5, 3), CardioPhase("high", 4, 8), CardioPhase("recovery", 3, 4),
            CardioPhase("high", 4, 8), CardioPhase("recovery", 3, 4),
        )
    )
    private val warmup = CardioPhasePlanner.buildSchedule(listOf(CardioPhase("warmup", 5, 3)))

    @Test
    fun `al arrancar el reloj marca la duracion de la fase y la barra esta vacia`() {
        val d = CardioPhaseDisplays.at(intervals, 0)!!
        assertEquals("Ritmo suave", d.title)
        assertEquals("5:00", d.clockLabel)
        assertEquals(0f, d.progress, 0f)
        assertEquals("Restan 19:00 de 19:00", d.blockLabel)
        assertEquals("Siguiente: Exigente (4 min)", d.nextLabel)
        assertFalse(d.finished)
    }

    @Test
    fun `a mitad de fase cuenta hacia atras y la barra avanza`() {
        val d = CardioPhaseDisplays.at(intervals, 100)!!
        assertEquals("3:20", d.clockLabel)
        assertEquals(0.3333f, d.progress, 0.001f)
        assertEquals("Restan 17:20 de 19:00", d.blockLabel)
    }

    @Test
    fun `un segundo antes del limite queda 0 01 y en el limite pasa a la fase siguiente`() {
        val before = CardioPhaseDisplays.at(intervals, 299)!!
        assertEquals("0:01", before.clockLabel)
        assertEquals("Ritmo suave", before.title)
        assertEquals(299f / 300f, before.progress, 0.0001f)
        val at = CardioPhaseDisplays.at(intervals, 300)!!
        assertEquals("Exigente", at.title)
        assertEquals("4:00", at.clockLabel)
        assertEquals(0f, at.progress, 0f)
        assertEquals("Restan 14:00 de 19:00", at.blockLabel)
        assertEquals("Empuja fuerte, casi corriendo", at.hint)
    }

    @Test
    fun `recorre las cinco fases con sus duraciones 5-4-3-4-3`() {
        val starts = intervals.map { CardioPhaseDisplays.at(intervals, it.startSecond)!! }
        assertEquals(listOf("5:00", "4:00", "3:00", "4:00", "3:00"), starts.map { it.clockLabel })
        assertEquals(
            listOf("Ritmo suave", "Exigente", "Recuperación", "Exigente", "Recuperación"),
            starts.map { it.title },
        )
        assertEquals(
            listOf(CardioTone.SOFT, CardioTone.HARD, CardioTone.RECOVERY, CardioTone.HARD, CardioTone.RECOVERY),
            starts.map { it.tone },
        )
        assertEquals("Recupera el aire, ritmo suave", starts[2].hint)
        assertNull(starts.last().nextLabel)
    }

    @Test
    fun `el bloque terminado muestra estado final con la barra llena`() {
        val d = CardioPhaseDisplays.at(intervals, 1140)!!
        assertTrue(d.finished)
        assertEquals("Bloque terminado", d.title)
        assertEquals("0:00", d.clockLabel)
        assertEquals(1f, d.progress, 0f)
        assertEquals("Restan 0:00 de 19:00", d.blockLabel)
        assertEquals(CardioTone.DONE, d.tone)
        assertNull(d.nextLabel)
        // Más allá del final (timer que sigue corriendo) se mantiene igual.
        assertEquals(d, CardioPhaseDisplays.at(intervals, 2000))
        assertFalse(CardioPhaseDisplays.at(intervals, 1139)!!.finished)
    }

    @Test
    fun `el calentamiento general de un bloque de 5 min se llama Calentamiento`() {
        val d = CardioPhaseDisplays.at(warmup, 60)!!
        assertEquals("Calentamiento", d.title)
        assertEquals("4:00", d.clockLabel)
        assertEquals("Restan 4:00 de 5:00", d.blockLabel)
        assertEquals(CardioTone.SOFT, d.tone)
        assertNull(d.nextLabel)
        assertTrue(CardioPhaseDisplays.at(warmup, 300)!!.finished)
    }

    @Test
    fun `el cardio libre sin fases no tiene presentacion por fase`() {
        assertNull(CardioPhaseDisplays.at(emptyList(), 0))
        assertNull(CardioPhaseDisplays.at(emptyList(), 650))
    }

    @Test
    fun `tiempos negativos se tratan como cero`() {
        val d = CardioPhaseDisplays.at(intervals, -5)!!
        assertEquals("5:00", d.clockLabel)
        assertEquals(0f, d.progress, 0f)
        assertEquals("0:00", CardioPhaseDisplays.formatClock(-3))
    }

    @Test
    fun `formatClock y restantes de fase y bloque`() {
        assertEquals("14:20", CardioPhaseDisplays.formatClock(860))
        assertEquals("19:00", CardioPhaseDisplays.formatClock(1140))
        val high = intervals[1]
        assertEquals(240, CardioPhaseDisplays.phaseRemaining(high, 300))
        assertEquals(0, CardioPhaseDisplays.phaseRemaining(high, 540))
        assertEquals(0, CardioPhaseDisplays.phaseRemaining(high, 9999))
        assertEquals(1000, CardioPhaseDisplays.blockRemaining(intervals, 140))
        assertEquals(0, CardioPhaseDisplays.blockRemaining(intervals, 5000))
        assertEquals(0, CardioPhaseDisplays.blockRemaining(emptyList(), 10))
        assertEquals(0.5f, CardioPhaseDisplays.phaseProgress(high, 420), 0f)
        assertEquals(0f, CardioPhaseDisplays.phaseProgress(high, 100), 0f)
        assertEquals(1f, CardioPhaseDisplays.phaseProgress(high, 900), 0f)
    }

    @Test
    fun `los tonos distinguen suave, exigente y recuperacion con colores distintos`() {
        assertEquals(CardioTone.SOFT, CardioPhaseDisplays.toneOf("easy"))
        assertEquals(CardioTone.SOFT, CardioPhaseDisplays.toneOf("warmup"))
        assertEquals(CardioTone.HARD, CardioPhaseDisplays.toneOf("high"))
        assertEquals(CardioTone.RECOVERY, CardioPhaseDisplays.toneOf("recovery"))
        for (dark in listOf(false, true)) {
            val accents = listOf(CardioTone.SOFT, CardioTone.HARD, CardioTone.RECOVERY)
                .map { CardioPhaseDisplays.colors(it, dark).accent }
            assertEquals(3, accents.toSet().size)
        }
        assertNotEquals(
            CardioPhaseDisplays.colors(CardioTone.SOFT, false),
            CardioPhaseDisplays.colors(CardioTone.SOFT, true),
        )
    }

    @Test
    fun `el color de acento tiene contraste de al menos 4,5 a 1 sobre su fondo en claro y oscuro`() {
        for (dark in listOf(false, true)) for (tone in CardioTone.values()) {
            val c = CardioPhaseDisplays.colors(tone, dark)
            val ratio = contrast(c.accent, c.container)
            assertTrue("$tone dark=$dark contraste $ratio", ratio >= 4.5)
        }
    }

    private fun luminance(argb: Long): Double {
        fun ch(shift: Int): Double {
            val v = ((argb shr shift) and 0xFF) / 255.0
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * ch(16) + 0.7152 * ch(8) + 0.0722 * ch(0)
    }

    private fun contrast(a: Long, b: Long): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun states(d: CardioPhaseDisplay) = d.stages.map { it.state }
    private val C = CardioStageState.COMPLETED
    private val U = CardioStageState.CURRENT
    private val F = CardioStageState.FUTURE

    @Test
    fun `etapa al inicio es fase 1 de 5`() {
        val d = CardioPhaseDisplays.at(intervals, 0)!!
        assertEquals(1, d.phaseIndex)
        assertEquals(5, d.phaseTotal)
        assertEquals("Fase 1 de 5", d.stageLabel)
        assertEquals(listOf(U, F, F, F, F), states(d))
    }

    @Test
    fun `etapa en el limite 299 y 300`() {
        assertEquals(1, CardioPhaseDisplays.at(intervals, 299)!!.phaseIndex)
        val d = CardioPhaseDisplays.at(intervals, 300)!!
        assertEquals(2, d.phaseIndex)
        assertEquals(listOf(C, U, F, F, F), states(d))
    }

    @Test
    fun `etapa fase 3 de los intervalos es recuperacion`() {
        val d = CardioPhaseDisplays.at(intervals, 5 * 60 + 4 * 60 + 10)!!
        assertEquals("Fase 3 de 5", d.stageLabel)
        assertEquals("Fase 3 de 5: Recuperación", d.stageDescription)
        assertEquals(listOf(C, C, U, F, F), states(d))
        assertEquals(
            listOf(CardioTone.SOFT, CardioTone.HARD, CardioTone.RECOVERY, CardioTone.HARD, CardioTone.RECOVERY),
            d.stages.map { it.tone },
        )
    }

    @Test
    fun `etapa fase 5 de los intervalos`() {
        val d = CardioPhaseDisplays.at(intervals, 16 * 60 + 1)!!
        assertEquals("Fase 5 de 5: Recuperación", d.stageDescription)
        assertEquals(listOf(C, C, C, C, U), states(d))
    }

    @Test
    fun `etapa con bloque terminado todas completas`() {
        val d = CardioPhaseDisplays.at(intervals, 19 * 60)!!
        assertEquals(5, d.phaseIndex)
        assertEquals(listOf(C, C, C, C, C), states(d))
        assertEquals("Bloque terminado: 5 de 5 fases completas", d.stageDescription)
    }

    @Test
    fun `etapa con una sola fase no muestra indicador`() {
        val d = CardioPhaseDisplays.at(warmup, 10)!!
        assertNull(d.stageLabel)
        assertNull(d.stageDescription)
        assertEquals(1, d.phaseTotal)
        assertNull(CardioPhaseDisplays.at(warmup, 300)!!.stageLabel)
    }

    @Test
    fun `etapa en cardio libre no hay display`() {
        assertNull(CardioPhaseDisplays.at(emptyList(), 100))
    }

    private val intervalPhases = listOf(
        CardioPhase("easy", 5, 3), CardioPhase("high", 4, 8), CardioPhase("recovery", 3, 4),
        CardioPhase("high", 4, 8), CardioPhase("recovery", 3, 4),
    )

    @Test
    fun `filas del resumen marcan completadas actual y futuras con nombre duracion y RPE`() {
        val rows = CardioPhaseDisplays.stageRows(intervalPhases, currentIndex = 2, finished = false)
        assertEquals(5, rows.size)
        assertEquals(
            listOf(CardioStageState.COMPLETED, CardioStageState.COMPLETED, CardioStageState.CURRENT, CardioStageState.FUTURE, CardioStageState.FUTURE),
            rows.map { it.state },
        )
        assertEquals("Ritmo suave", rows[0].name)
        assertEquals("5 min", rows[0].durationLabel)
        assertEquals("RPE 3", rows[0].rpeLabel)
        assertEquals(CardioTone.HARD, rows[1].tone)
        assertEquals("Recuperación, 3 min, RPE 4, actual", rows[2].description)
    }

    @Test
    fun `filas del resumen con el bloque terminado quedan todas completas`() {
        val rows = CardioPhaseDisplays.stageRows(intervalPhases, currentIndex = 5, finished = true)
        assertTrue(rows.all { it.state == CardioStageState.COMPLETED })
    }

    @Test
    fun `filas del resumen descartan fases de 0 min y omiten RPE 0`() {
        val rows = CardioPhaseDisplays.stageRows(listOf(CardioPhase("warmup", 0, 2), CardioPhase("warmup", 5, 0)), 0, false)
        assertEquals(1, rows.size)
        assertNull(rows[0].rpeLabel)
        assertEquals("Calentamiento, 5 min, actual", rows[0].description)
    }

    @Test
    fun `filas del resumen coinciden con las etapas de la tira`() {
        val rows = CardioPhaseDisplays.stageRows(intervalPhases, 1, false)
        val stages = CardioPhaseDisplays.at(intervals, 5 * 60 + 10)!!.stages
        assertEquals(stages.map { it.state }, rows.map { it.state })
        assertEquals(stages.map { it.tone }, rows.map { it.tone })
    }

    @Test
    fun `sin fases no hay filas`() {
        assertTrue(CardioPhaseDisplays.stageRows(emptyList(), 0, false).isEmpty())
    }
}
