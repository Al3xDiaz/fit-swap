package com.example.fitswap.timer

import com.example.fitswap.data.repository.SettingsRepository
import com.example.fitswap.domain.logic.AlertDeviceState
import com.example.fitswap.domain.logic.AlertPolicy
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** Tipos de aviso sonoro de la app; cada uno tiene su propio chime y patrón de vibración. */
enum class AlertKind { REST_DONE, PHASE_CHANGE, MILESTONE, GRACE_TICK }

/**
 * Reproduce un aviso (sonido propio + vibración) respetando el interruptor de Ajustes, el modo
 * silencio y No molestar, y cediendo el foco de audio para que la música del usuario se pause
 * mientras suena y luego se reanude.
 */
interface AudioAlertPlayer {
    suspend fun play(kind: AlertKind)
}

/** Piezas dependientes de Android que usa [DefaultAudioAlertPlayer]; separadas para probar el flujo en JVM. */
interface AlertBackend {
    fun deviceState(): AlertDeviceState

    /** Pide foco transitorio que permite bajar el volumen de otras apps (ducking, sin pausarlas) (`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`); `true` si se concedió. */
    fun requestFocus(): Boolean

    /** Devuelve el foco (la música ajena se reanuda). Idempotente. */
    fun abandonFocus()

    /** Empieza el chime; [onFinished] se invoca al terminar o ante error. `false` si no pudo empezar. */
    fun startChime(kind: AlertKind, onFinished: () -> Unit): Boolean

    fun vibrate(kind: AlertKind)
}

/** Cuánto se mantiene el bajón de volumen cuando no hay chime (aprox. lo que dura el sonido). */
const val SILENT_DUCK_MILLIS = 1_500L

/** Flujo: decidir según ajuste/dispositivo -> pedir foco -> sonar -> abandonar foco al terminar o fallar. */
@Singleton
class DefaultAudioAlertPlayer @Inject constructor(
    private val backend: AlertBackend,
    private val settingsRepository: SettingsRepository,
) : AudioAlertPlayer {

    override suspend fun play(kind: AlertKind) {
        val enabled = settingsRepository.observeSettings().first().alertsEnabled
        val output = AlertPolicy.decide(enabled, backend.deviceState())
        if (output.vibrate) runCatching { backend.vibrate(kind) }
        if (!output.duck) return
        // El pitido de la cuenta atrás es uno por segundo: sin sonido no tiene sentido bajar la música cada vez.
        if (kind == AlertKind.GRACE_TICK && !output.sound) return
        if (!backend.requestFocus()) return
        if (!output.sound) {
            // Sin pitido (silencio, vibración, volumen 0): el bajón de volumen de la música es la señal.
            delay(SILENT_DUCK_MILLIS)
            backend.abandonFocus()
            return
        }
        val started = runCatching { backend.startChime(kind) { backend.abandonFocus() } }.getOrDefault(false)
        if (!started) backend.abandonFocus()
    }
}
