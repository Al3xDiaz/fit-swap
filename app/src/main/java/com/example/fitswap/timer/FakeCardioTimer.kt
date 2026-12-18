package com.example.fitswap.timer

import com.example.fitswap.domain.model.CardioPhase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Fake para tests JVM: no simula el loop real (vive en [CardioTimerService], fuera del alcance
 * de un test unitario de ViewModel) — solo publica el estado. */
class FakeCardioTimer(private val graceSeconds: Int = 0) : CardioTimer {
    private val _state = MutableStateFlow(CardioTimerState(CardioTimerStatus.STOPPED, 0))
    override val state: StateFlow<CardioTimerState> = _state.asStateFlow()

    /** Fases con las que se arrancó el último [start] (para verificar en tests). */
    var startedWithPhases: List<CardioPhase>? = null
        private set

    override fun start(phases: List<CardioPhase>) {
        startedWithPhases = phases
        _state.value = if (graceSeconds > 0) {
            CardioTimerState(CardioTimerStatus.GRACE, 0, graceSeconds)
        } else {
            CardioTimerState(CardioTimerStatus.RUNNING, 0)
        }
    }

    /** Solo para tests: avanza la gracia a [remaining] s (0 = arranca el cronómetro). */
    fun advanceGraceTo(remaining: Int) {
        _state.value = if (remaining > 0) {
            CardioTimerState(CardioTimerStatus.GRACE, 0, remaining)
        } else {
            CardioTimerState(CardioTimerStatus.RUNNING, 0)
        }
    }

    override fun cancelGrace() {
        if (_state.value.status == CardioTimerStatus.GRACE) _state.value = CardioTimerState(CardioTimerStatus.STOPPED, 0)
    }

    override fun pause() {
        _state.update { it.copy(status = CardioTimerStatus.PAUSED) }
    }

    override fun resume() {
        _state.update { it.copy(status = CardioTimerStatus.RUNNING) }
    }

    override fun stop() {
        _state.update { it.copy(status = CardioTimerStatus.STOPPED) }
    }

    /** Solo para tests: simula el paso del tiempo sin loop real. */
    fun advanceTo(seconds: Int) {
        _state.update { it.copy(elapsedSeconds = seconds) }
    }
}
