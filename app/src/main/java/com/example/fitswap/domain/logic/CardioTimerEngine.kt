package com.example.fitswap.domain.logic

/** Fase del motor del timer de cardio (independiente de Android; el servicio la traduce a `CardioTimerStatus`). */
enum class CardioEnginePhase { STOPPED, GRACE, RUNNING, PAUSED }

/** Hechos que el servicio debe convertir en sonido/notificación. */
sealed interface CardioEngineEvent {
    /** Pitido de la cuenta atrás de gracia; [remaining] va de la gracia configurada a 1. */
    data class GraceTick(val remaining: Int) : CardioEngineEvent
    /** La gracia terminó y el cronómetro arrancó (sonido de "ya"). */
    data object GraceFinished : CardioEngineEvent
    data class PhaseChanged(val change: CardioPhaseChange) : CardioEngineEvent
    data class Milestone(val minutes: Int) : CardioEngineEvent
}

/**
 * Lógica pura del timer de cardio con reloj inyectado (milisegundos monótonos): al iniciar hay una
 * cuenta atrás de gracia ([graceSeconds]) que NO suma a [elapsedSeconds] ni a las fases; al
 * reanudar tras una pausa no hay gracia. [tick] se llama con el reloj actual y devuelve los
 * eventos ocurridos (el sistema puede dormir y saltarse segundos: se avisa solo del último).
 */
class CardioTimerEngine(
    graceSeconds: Int = GRACE_SECONDS,
    private val milestoneIntervalSeconds: Int = 600,
) {
    /** Gracia de la sesión en curso; se fija en cada [start] (el ajuste se lee al iniciar, no se cachea). */
    var graceSeconds: Int = graceSeconds.coerceAtLeast(0)
        private set
    var phase: CardioEnginePhase = CardioEnginePhase.STOPPED
        private set
    var elapsedSeconds: Int = 0
        private set
    var graceRemaining: Int = 0
        private set
    var schedule: List<CardioSegment> = emptyList()
        private set

    private var graceStartMillis = 0L
    private var runStartMillis = 0L
    private var baseElapsedSeconds = 0

    /**
     * Arranca una sesión nueva: entra en gracia y emite el primer pitido. [graceSeconds] (el ajuste
     * del usuario leído al iniciar) sustituye al del constructor; con 0 arranca directo en RUNNING,
     * sin estado GRACE ni eventos de gracia.
     */
    fun start(
        schedule: List<CardioSegment>,
        nowMillis: Long,
        graceSeconds: Int = this.graceSeconds,
    ): List<CardioEngineEvent> {
        this.graceSeconds = graceSeconds.coerceAtLeast(0)
        this.schedule = schedule
        elapsedSeconds = 0
        baseElapsedSeconds = 0
        if (graceSeconds <= 0) {
            beginRunning(nowMillis)
            return emptyList()
        }
        phase = CardioEnginePhase.GRACE
        graceStartMillis = nowMillis
        graceRemaining = graceSeconds
        return listOf(CardioEngineEvent.GraceTick(graceSeconds))
    }

    fun tick(nowMillis: Long): List<CardioEngineEvent> {
        val events = mutableListOf<CardioEngineEvent>()
        if (phase == CardioEnginePhase.GRACE) {
            val passed = ((nowMillis - graceStartMillis) / 1000).toInt().coerceAtLeast(0)
            val remaining = (graceSeconds - passed).coerceAtLeast(0)
            if (remaining > 0) {
                if (remaining < graceRemaining) events += CardioEngineEvent.GraceTick(remaining)
                graceRemaining = remaining
                return events
            }
            // El cronómetro cuenta desde el final exacto de la gracia, no desde este tick.
            beginRunning(graceStartMillis + graceSeconds * 1000L)
            events += CardioEngineEvent.GraceFinished
        }
        if (phase == CardioEnginePhase.RUNNING) {
            val previous = elapsedSeconds
            elapsedSeconds = maxOf(previous, baseElapsedSeconds + ((nowMillis - runStartMillis) / 1000).toInt())
            if (schedule.isNotEmpty()) {
                CardioPhasePlanner.changesBetween(schedule, previous, elapsedSeconds).lastOrNull()
                    ?.let { events += CardioEngineEvent.PhaseChanged(it) }
            } else if (CardioPhasePlanner.milestoneReached(schedule, previous, elapsedSeconds, milestoneIntervalSeconds)) {
                events += CardioEngineEvent.Milestone(elapsedSeconds / 60)
            }
        }
        return events
    }

    fun pause(nowMillis: Long): List<CardioEngineEvent> {
        if (phase != CardioEnginePhase.RUNNING) return emptyList()
        val events = tick(nowMillis)
        phase = CardioEnginePhase.PAUSED
        return events
    }

    /** Reanuda sin cuenta atrás de gracia. */
    fun resume(nowMillis: Long) {
        if (phase != CardioEnginePhase.PAUSED) return
        baseElapsedSeconds = elapsedSeconds
        runStartMillis = nowMillis
        phase = CardioEnginePhase.RUNNING
    }

    /** Cancela solo durante la gracia: vuelve a detenido sin tiempo; `false` si no estaba en gracia. */
    fun cancelGrace(): Boolean {
        if (phase != CardioEnginePhase.GRACE) return false
        reset()
        return true
    }

    /** Detiene conservando [elapsedSeconds]; en gracia equivale a cancelar (no hay nada que registrar). */
    fun stop(nowMillis: Long) {
        when (phase) {
            CardioEnginePhase.GRACE -> reset()
            CardioEnginePhase.RUNNING -> { tick(nowMillis); phase = CardioEnginePhase.STOPPED }
            else -> phase = CardioEnginePhase.STOPPED
        }
    }

    private fun beginRunning(startMillis: Long) {
        phase = CardioEnginePhase.RUNNING
        graceRemaining = 0
        baseElapsedSeconds = 0
        elapsedSeconds = 0
        runStartMillis = startMillis
    }

    private fun reset() {
        phase = CardioEnginePhase.STOPPED
        graceRemaining = 0
        elapsedSeconds = 0
        baseElapsedSeconds = 0
    }

    companion object {
        const val GRACE_SECONDS = com.example.fitswap.domain.model.DEFAULT_CARDIO_GRACE_SECONDS
    }
}
