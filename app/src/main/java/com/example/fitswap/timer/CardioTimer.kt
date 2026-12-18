package com.example.fitswap.timer

import com.example.fitswap.domain.model.CardioPhase
import kotlinx.coroutines.flow.StateFlow

/** [GRACE]: cuenta atrás previa (ajustable) tras pulsar "Iniciar"; el cronómetro aún no corre. */
enum class CardioTimerStatus { STOPPED, GRACE, RUNNING, PAUSED }

/** [graceSecondsRemaining] solo es > 0 en [CardioTimerStatus.GRACE]; en gracia [elapsedSeconds] es 0. */
data class CardioTimerState(
    val status: CardioTimerStatus,
    val elapsedSeconds: Int,
    val graceSecondsRemaining: Int = 0,
)

/**
 * Contrato observado por `ActiveExerciseViewModel` para el timer de cardio — a diferencia de
 * [RestTimer] (cuenta regresiva con total conocido, se auto-inicia), este cuenta hacia arriba
 * desde 0 y requiere control manual (iniciar/pausar/reanudar/detener), ver [CardioTimerService].
 */
interface CardioTimer {
    val state: StateFlow<CardioTimerState>
    /** [phases] (vacío = cardio libre) define los avisos por fase del timer. */
    fun start(phases: List<CardioPhase> = emptyList())
    fun pause()
    fun resume()
    fun stop()
    /** Cancela la cuenta atrás de gracia: vuelve a detenido sin registrar nada. Sin efecto fuera de la gracia. */
    fun cancelGrace()
}
