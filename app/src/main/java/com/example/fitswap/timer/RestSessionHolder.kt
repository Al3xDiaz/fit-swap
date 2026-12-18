package com.example.fitswap.timer

import com.example.fitswap.data.di.ApplicationScope
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Dueño del estado del descanso fuera de cualquier ViewModel de pantalla: sobrevive a la
 * navegación entre ejercicios y a recrear el ViewModel. El conteo, el sonido y la notificación
 * siguen siendo de [RestTimer]/`RestTimerService`; esto solo añade "quién lo arrancó, de qué tipo
 * y si terminó" para el globo flotante y la tarjeta "Siguiente ejercicio".
 */
@Singleton
class RestSessionHolder @Inject constructor(
    private val restTimer: RestTimer,
    @ApplicationScope scope: CoroutineScope,
) {
    private val _session = MutableStateFlow<RestSession?>(null)
    val session: StateFlow<RestSession?> = _session.asStateFlow()

    val bubble: Flow<RestBubbleState?> = combine(_session, restTimer.remainingSeconds, RestSessions::toBubble)

    init {
        scope.launch {
            restTimer.remainingSeconds.collect { remaining -> _session.update { RestSessions.onRemaining(it, remaining) } }
        }
    }

    fun start(kind: RestKind, ownerExerciseId: String, totalSeconds: Int) {
        if (kind == RestKind.BETWEEN_EXERCISES) restTimer.startBetweenExercises(totalSeconds) else restTimer.start(totalSeconds)
        _session.value = RestSessions.started(kind, ownerExerciseId, totalSeconds, restTimer.remainingSeconds.value)
    }

    /** Suma [seconds] a lo que queda (o arranca desde [seconds] si ya terminó), conservando tipo y dueño. */
    fun extend(seconds: Int) {
        val current = _session.value ?: return
        start(current.kind, current.ownerExerciseId, (restTimer.remainingSeconds.value ?: 0) + seconds)
    }

    /** X / "Saltar": cancela el timer y limpia el estado. */
    fun close() {
        _session.value = null
        restTimer.cancel()
    }

    /** Un ViewModel de ejercicio se creó: se cancela el descanso de serie de otro ejercicio. */
    fun onExerciseEntered(exerciseId: String) {
        val before = _session.value
        val after = RestSessions.onExerciseEntered(before, exerciseId)
        if (after !== before) {
            _session.value = after
            restTimer.cancel()
        }
    }

    fun cancelSetRest() {
        val before = _session.value
        if (before?.kind != RestKind.SET) return
        _session.value = null
        restTimer.cancel()
    }

    fun hideFinishedBubble() = _session.update { RestSessions.hideFinishedBubble(it) }
}
