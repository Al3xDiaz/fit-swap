package com.example.fitswap.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.os.Build
import androidx.annotation.RequiresApi

/** Canal de avisos (fin de descanso, cambio de fase de cardio, hitos). Id nuevo a propósito: el
 * sonido de un canal es inmutable una vez creado, y los canales anteriores (con el tono del
 * sistema) se borran en [createFitSwapNotificationChannels]. Es mudo y sin vibración: el sonido
 * propio y la vibración los gestiona [AudioAlertPlayer] (así puede pedir foco de audio, pausar la
 * música ajena y respetar el interruptor "Sonido y vibración de avisos"); el canal solo aporta
 * el aviso visible en pantalla. */
const val ALERT_CHANNEL_ID = "fitswap_alerts_v2"

// "cardio_timer_progress" era IMPORTANCE_LOW: en la pantalla de bloqueo Android lo reducía a un icono.
// La importancia de un canal no se puede subir una vez creado, por eso el canal nuevo lleva otro id.
private val LEGACY_CHANNEL_IDS = listOf("rest_timer_done", "cardio_timer_milestone", "cardio_timer_progress")

/** Canales de progreso (silenciosos: se actualizan cada segundo) y de avisos. Los canales solo
 * existen desde Android 8 (API 26); en versiones anteriores `NotificationCompat.Builder` no los
 * necesita.
 *
 * Extraído de [com.example.fitswap.FitSwapApp] para poder invocarse también desde
 * `HiltTestRunner`: los tests instrumentados corren sobre `HiltTestApplication`, que no ejecuta
 * `FitSwapApp.onCreate()` — sin esto, los foreground services de los timers crashean con
 * "invalid channel for service notification" apenas un test los arranca. */
@RequiresApi(Build.VERSION_CODES.O)
fun Context.createFitSwapNotificationChannels() {
    val notificationManager = getSystemService(NotificationManager::class.java)

    LEGACY_CHANNEL_IDS.forEach { notificationManager.deleteNotificationChannel(it) }

    val progressChannel = NotificationChannel(
        REST_TIMER_PROGRESS_CHANNEL_ID,
        "Descanso en curso",
        NotificationManager.IMPORTANCE_LOW,
    ).apply {
        description = "Muestra el tiempo restante del descanso entre series"
        setSound(null, null)
    }

    val cardioProgressChannel = NotificationChannel(
        CARDIO_PROGRESS_CHANNEL_ID,
        "Cardio en curso",
        // DEFAULT (no LOW) para que la pantalla de bloqueo muestre la tarjeta completa y no solo un
        // icono; sigue siendo silencioso (sin sonido ni vibración, los gestiona AudioAlertPlayer).
        NotificationManager.IMPORTANCE_DEFAULT,
    ).apply {
        description = "Muestra la fase y el tiempo del timer de cardio"
        setSound(null, null)
        enableVibration(false)
        // Visible en la pantalla de bloqueo (progreso como "widget"); cambiarlo no afecta a canales ya creados si el usuario lo editó.
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
    }

    val alertChannel = NotificationChannel(
        ALERT_CHANNEL_ID,
        "Avisos de entrenamiento",
        NotificationManager.IMPORTANCE_HIGH,
    ).apply {
        description = "Fin de descanso y cambios de fase del cardio (el sonido lo reproduce la app)"
        setSound(null, null)
        enableVibration(false)
    }

    notificationManager.createNotificationChannels(listOf(progressChannel, cardioProgressChannel, alertChannel))
}

/** Intent a los ajustes del canal del cardio (Android 8+); desde ahí el usuario controla, p. ej.,
 * si la tarjeta aparece en la pantalla de bloqueo. */
@RequiresApi(Build.VERSION_CODES.O)
fun cardioChannelSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .putExtra(Settings.EXTRA_CHANNEL_ID, CARDIO_PROGRESS_CHANNEL_ID)
