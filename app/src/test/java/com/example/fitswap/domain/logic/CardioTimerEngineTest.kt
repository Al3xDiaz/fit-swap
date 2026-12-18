package com.example.fitswap.domain.logic

import com.example.fitswap.domain.model.CardioPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardioTimerEngineTest {

    private val free = emptyList<CardioSegment>()
    private fun block(vararg phases: Pair<String, Int>) =
        CardioPhasePlanner.buildSchedule(phases.map { CardioPhase(it.first, it.second, 0) })

    /** Avanza el reloj virtual de 1 s en 1 s hasta [toMillis] y junta los eventos. */
    private fun CardioTimerEngine.run(fromMillis: Long, toMillis: Long): List<CardioEngineEvent> {
        val all = mutableListOf<CardioEngineEvent>()
        var t = fromMillis
        while (t < toMillis) {
            t += 1000
            all += tick(t)
        }
        return all
    }

    @Test
    fun `al iniciar entra en gracia con 5 s y emite el primer pitido`() {
        val engine = CardioTimerEngine()
        val events = engine.start(free, 0)
        assertEquals(CardioEnginePhase.GRACE, engine.phase)
        assertEquals(5, engine.graceRemaining)
        assertEquals(0, engine.elapsedSeconds)
        assertEquals(listOf<CardioEngineEvent>(CardioEngineEvent.GraceTick(5)), events)
    }

    @Test
    fun `la gracia cuenta 5 4 3 2 1 y luego arranca con el sonido de inicio`() {
        val engine = CardioTimerEngine()
        val events = engine.start(free, 0).toMutableList()
        events += engine.run(0, 5000)
        assertEquals(
            listOf(
                CardioEngineEvent.GraceTick(5), CardioEngineEvent.GraceTick(4), CardioEngineEvent.GraceTick(3),
                CardioEngineEvent.GraceTick(2), CardioEngineEvent.GraceTick(1), CardioEngineEvent.GraceFinished,
            ),
            events,
        )
        assertEquals(CardioEnginePhase.RUNNING, engine.phase)
        assertEquals(0, engine.elapsedSeconds)
    }

    @Test
    fun `durante la gracia el tiempo transcurrido sigue en 0`() {
        val engine = CardioTimerEngine()
        engine.start(free, 0)
        engine.tick(3_200)
        assertEquals(2, engine.graceRemaining)
        assertEquals(0, engine.elapsedSeconds)
        assertEquals(CardioEnginePhase.GRACE, engine.phase)
    }

    @Test
    fun `los 5 s de gracia no suman al cronometro`() {
        val engine = CardioTimerEngine()
        engine.start(free, 0)
        engine.run(0, 5000)
        engine.run(5000, 15_000)
        assertEquals(10, engine.elapsedSeconds)
    }

    @Test
    fun `el calentamiento sigue siendo 5 00 exactos tras la gracia`() {
        val engine = CardioTimerEngine()
        val warmup = block("warmup" to 5)
        engine.start(warmup, 0)
        val events = engine.run(0, 5000 + 299_000)
        assertEquals(299, engine.elapsedSeconds)
        assertEquals(1, CardioPhasePlanner.statusAt(warmup, engine.elapsedSeconds)!!.remainingSeconds)
        assertTrue(events.none { it is CardioEngineEvent.PhaseChanged })
        val end = engine.tick(5000 + 300_000)
        assertEquals(300, engine.elapsedSeconds)
        assertEquals(1, end.filterIsInstance<CardioEngineEvent.PhaseChanged>().size)
    }

    @Test
    fun `cancelar en gracia vuelve a detenido sin tiempo y sin eventos posteriores`() {
        val engine = CardioTimerEngine()
        engine.start(free, 0)
        engine.tick(2_000)
        assertTrue(engine.cancelGrace())
        assertEquals(CardioEnginePhase.STOPPED, engine.phase)
        assertEquals(0, engine.elapsedSeconds)
        assertEquals(0, engine.graceRemaining)
        assertTrue(engine.tick(20_000).isEmpty())
        assertEquals(0, engine.elapsedSeconds)
    }

    @Test
    fun `cancelar fuera de la gracia no hace nada`() {
        val engine = CardioTimerEngine()
        engine.start(free, 0)
        engine.run(0, 8000)
        assertFalse(engine.cancelGrace())
        assertEquals(CardioEnginePhase.RUNNING, engine.phase)
        assertEquals(3, engine.elapsedSeconds)
    }

    @Test
    fun `detener durante la gracia equivale a cancelar`() {
        val engine = CardioTimerEngine()
        engine.start(free, 0)
        engine.stop(1_000)
        assertEquals(CardioEnginePhase.STOPPED, engine.phase)
        assertEquals(0, engine.elapsedSeconds)
    }

    @Test
    fun `pausar y reanudar no tiene gracia y el tiempo de pausa no cuenta`() {
        val engine = CardioTimerEngine()
        engine.start(free, 0)
        engine.run(0, 15_000) // 10 s corriendo
        engine.pause(15_000)
        assertEquals(CardioEnginePhase.PAUSED, engine.phase)
        engine.tick(60_000)
        assertEquals(10, engine.elapsedSeconds)

        val events = engine.also { it.resume(60_000) }.tick(61_000)
        assertEquals(CardioEnginePhase.RUNNING, engine.phase)
        assertEquals(0, engine.graceRemaining)
        assertTrue(events.none { it is CardioEngineEvent.GraceTick })
        assertEquals(11, engine.elapsedSeconds)
    }

    @Test
    fun `detener conserva el tiempo registrado sin los 5 s de gracia`() {
        val engine = CardioTimerEngine()
        engine.start(free, 100)
        engine.run(100, 5100 + 30_000)
        engine.stop(5100 + 30_000)
        assertEquals(CardioEnginePhase.STOPPED, engine.phase)
        assertEquals(30, engine.elapsedSeconds)
    }

    @Test
    fun `un tick tardio tras dormir salta los pitidos pero arranca bien`() {
        val engine = CardioTimerEngine()
        engine.start(free, 0)
        val events = engine.tick(7_500)
        assertEquals(listOf<CardioEngineEvent>(CardioEngineEvent.GraceFinished), events)
        assertEquals(2, engine.elapsedSeconds)
    }

    @Test
    fun `una nueva sesion reinicia a 0 y vuelve a tener gracia`() {
        val engine = CardioTimerEngine()
        engine.start(free, 0)
        engine.run(0, 20_000)
        engine.stop(20_000)
        engine.start(free, 30_000)
        assertEquals(CardioEnginePhase.GRACE, engine.phase)
        assertEquals(0, engine.elapsedSeconds)
        assertEquals(5, engine.graceRemaining)
    }

    @Test
    fun `cardio libre avisa cada 10 min medidos sin la gracia`() {
        val engine = CardioTimerEngine()
        engine.start(free, 0)
        val events = engine.run(0, 5000 + 599_000)
        assertTrue(events.none { it is CardioEngineEvent.Milestone })
        val last = engine.tick(5000 + 600_000)
        assertEquals(listOf<CardioEngineEvent>(CardioEngineEvent.Milestone(10)), last)
    }

    @Test
    fun `todos los tipos de cardio pasan por la gracia antes de correr`() {
        val schedules = mapOf(
            "calentamiento" to block("warmup" to 5),
            "intervalos" to block("warmup" to 5, "high" to 4, "recovery" to 3, "high" to 4),
            "caminata" to block("easy" to 30),
            "libre" to free,
        )
        schedules.forEach { (name, schedule) ->
            val engine = CardioTimerEngine()
            engine.start(schedule, 0)
            assertEquals(name, CardioEnginePhase.GRACE, engine.phase)
            engine.run(0, 5000)
            assertEquals(name, CardioEnginePhase.RUNNING, engine.phase)
            assertEquals(name, 0, engine.elapsedSeconds)
            engine.run(5000, 6000)
            assertEquals(name, 1, engine.elapsedSeconds)
        }
    }

    @Test
    fun `con intervalos el cambio de fase llega a los segundos del bloque no del reloj`() {
        val engine = CardioTimerEngine()
        val schedule = block("warmup" to 1, "high" to 1)
        engine.start(schedule, 0)
        val events = engine.run(0, 5000 + 60_000)
        val changes = events.filterIsInstance<CardioEngineEvent.PhaseChanged>()
        assertEquals(1, changes.size)
        assertEquals("high", changes.single().change.next?.kind)
        assertEquals(60, engine.elapsedSeconds)
    }

    @Test
    fun `sin gracia configurada arranca corriendo`() {
        val engine = CardioTimerEngine(graceSeconds = 0)
        assertTrue(engine.start(free, 0).isEmpty())
        assertEquals(CardioEnginePhase.RUNNING, engine.phase)
    }

    @Test
    fun `con gracia 0 al iniciar arranca en RUNNING sin eventos ni estado GRACE`() {
        val engine = CardioTimerEngine()
        assertTrue(engine.start(free, 0, graceSeconds = 0).isEmpty())
        assertEquals(CardioEnginePhase.RUNNING, engine.phase)
        assertEquals(0, engine.graceRemaining)
        val events = engine.run(0, 3000)
        assertTrue(events.none { it is CardioEngineEvent.GraceTick || it is CardioEngineEvent.GraceFinished })
        assertEquals(3, engine.elapsedSeconds)
    }

    @Test
    fun `la gracia configurada 3 10 y 15 cuenta desde su valor y dura exactamente eso`() {
        listOf(3, 10, 15).forEach { grace ->
            val engine = CardioTimerEngine()
            val events = engine.start(free, 0, graceSeconds = grace).toMutableList()
            assertEquals(listOf<CardioEngineEvent>(CardioEngineEvent.GraceTick(grace)), events)
            assertEquals(grace, engine.graceRemaining)
            events += engine.run(0, grace * 1000L - 1000)
            assertEquals(CardioEnginePhase.GRACE, engine.phase)
            events += engine.run(grace * 1000L - 1000, grace * 1000L)
            assertEquals(CardioEnginePhase.RUNNING, engine.phase)
            assertEquals(
                (grace downTo 1).toList(),
                events.filterIsInstance<CardioEngineEvent.GraceTick>().map { it.remaining },
            )
            assertEquals(1, events.count { it is CardioEngineEvent.GraceFinished })
            assertEquals(0, engine.elapsedSeconds)
        }
    }

    @Test
    fun `la gracia se relee en cada start y no queda cacheada`() {
        val engine = CardioTimerEngine()
        engine.start(free, 0, graceSeconds = 10)
        engine.stop(0)
        assertTrue(engine.start(free, 0, graceSeconds = 0).isEmpty())
        assertEquals(CardioEnginePhase.RUNNING, engine.phase)
        engine.stop(0)
        engine.start(free, 0, graceSeconds = 3)
        assertEquals(3, engine.graceRemaining)
    }
}
