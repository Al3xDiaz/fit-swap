package com.example.fitswap.timer

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Fake para tests JVM: [start] solo publica el total inicial, no simula el conteo en tiempo real
 * (el conteo real vive en [RestTimerService], fuera del alcance de un test unitario de ViewModel). */
class FakeRestTimer : RestTimer {
    private val _remainingSeconds = MutableStateFlow<Int?>(null)
    override val remainingSeconds: StateFlow<Int?> = _remainingSeconds.asStateFlow()

    /** Solo para tests: último descanso arrancado y si fue entre ejercicios. */
    var lastStartedSeconds: Int? = null
        private set
    var lastStartedBetweenExercises: Boolean = false
        private set

    override fun start(totalSeconds: Int) {
        lastStartedSeconds = totalSeconds
        lastStartedBetweenExercises = false
        _remainingSeconds.value = totalSeconds
    }

    override fun startBetweenExercises(totalSeconds: Int) {
        start(totalSeconds)
        lastStartedBetweenExercises = true
    }

    override fun cancel() {
        _remainingSeconds.value = null
    }

    /** Solo para tests: simula que el descanso terminó. */
    fun complete() {
        _remainingSeconds.value = 0 // el servicio real publica 0 antes de limpiar
        _remainingSeconds.value = null
    }
}
