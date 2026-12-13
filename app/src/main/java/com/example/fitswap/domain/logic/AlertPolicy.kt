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

data class AlertOutput(val sound: Boolean, val vibrate: Boolean)

/** Decide sonido/vibración de un aviso: el interruptor de Ajustes, el modo silencio y No molestar mandan. */
object AlertPolicy {
    fun decide(enabled: Boolean, device: AlertDeviceState): AlertOutput {
        if (!enabled || device.doNotDisturb || device.ringerSilent) return AlertOutput(sound = false, vibrate = false)
        return AlertOutput(
            sound = device.ringerNormal && device.notificationVolumeAudible,
            vibrate = true,
        )
    }
}
