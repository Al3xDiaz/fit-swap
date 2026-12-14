package com.example.fitswap.domain.logic

/** Estado del dispositivo relevante para decidir si un aviso suena o vibra. */
data class AlertDeviceState(
    /** `true` si el timbre está en modo normal (ni silencio ni vibración). */
    val ringerNormal: Boolean,
    /** `true` si el timbre está en silencio total (no vibra). */
    val ringerSilent: Boolean,
    /** `true` si No molestar bloquea las interrupciones. */
    val doNotDisturb: Boolean,
    /** `true` si el volumen de notificaciones es mayor que cero. */
    val notificationVolumeAudible: Boolean,
)

/**
 * [duck]: pedir foco de audio transitorio para que la música ajena baje de volumen. Es la señal
 * de "terminó la fase/el descanso", así que se da aunque el teléfono esté en silencio (como un
 * temporizador de gimnasio): el bajón de volumen se nota sin necesidad de pitido.
 */
data class AlertOutput(val sound: Boolean, val vibrate: Boolean, val duck: Boolean = false)

/** Decide sonido/vibración/bajón de volumen de un aviso: el interruptor de Ajustes manda; el silencio y No molestar solo quitan el pitido y la vibración. */
object AlertPolicy {
    fun decide(enabled: Boolean, device: AlertDeviceState): AlertOutput {
        if (!enabled) return AlertOutput(sound = false, vibrate = false, duck = false)
        if (device.doNotDisturb || device.ringerSilent) return AlertOutput(sound = false, vibrate = false, duck = true)
        return AlertOutput(
            sound = device.ringerNormal && device.notificationVolumeAudible,
            vibrate = true,
            duck = true,
        )
    }
}
