package com.example.fitswap.timer

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.fitswap.R
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val REST_TIMER_PROGRESS_CHANNEL_ID = "rest_timer_progress"
private const val PROGRESS_NOTIFICATION_ID = 1001
private const val DONE_NOTIFICATION_ID = 1002
private const val ALERT_TAIL_MILLIS = 1_600L
private const val OPEN_APP_REQUEST_CODE = 1
internal const val ACTION_CANCEL = "com.example.fitswap.timer.ACTION_CANCEL"

/**
 * Foreground service que corre el descanso entre series independiente de la pantalla/ViewModel
 * (ver [RestTimerController]): mientras cuenta, muestra una notificación silenciosa persistente
 * con el tiempo restante; al llegar a cero dispara una notificación con sonido en un canal
 * separado y se detiene.
 */
@AndroidEntryPoint
class RestTimerService : Service() {

    @Inject lateinit var restTimerController: AndroidRestTimerController
    @Inject lateinit var audioAlertPlayer: AudioAlertPlayer

    private val scope = CoroutineScope(SupervisorJob())
    private var tickJob: Job? = null
    private var betweenExercises = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            cancelCountdown()
            return START_NOT_STICKY
        }
        val totalSeconds = intent?.getIntExtra(EXTRA_TOTAL_SECONDS, 0) ?: 0
        betweenExercises = intent?.getBooleanExtra(EXTRA_BETWEEN_EXERCISES, false) ?: false
        startCountdown(totalSeconds)
        return START_NOT_STICKY
    }

    /** Cancela el descanso en curso desde la acción "Cancelar" de la notificación — mismo
     * cierre que al llegar a cero, pero sin disparar la notificación de "descanso terminado". */
    private fun cancelCountdown() {
        tickJob?.cancel()
        restTimerController.updateRemaining(null)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startCountdown(totalSeconds: Int) {
        tickJob?.cancel()
        startForeground(PROGRESS_NOTIFICATION_ID, progressNotification(totalSeconds))
        restTimerController.updateRemaining(totalSeconds)
        tickJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1_000)
                remaining--
                restTimerController.updateRemaining(remaining)
                notificationManager.notify(PROGRESS_NOTIFICATION_ID, progressNotification(totalSeconds, remaining))
            }
            restTimerController.updateRemaining(null)
            notificationManager.notify(DONE_NOTIFICATION_ID, doneNotification())
            audioAlertPlayer.play(AlertKind.REST_DONE)
            // Mantiene el proceso en primer plano mientras suena el chime (~1,5 s).
            delay(ALERT_TAIL_MILLIS)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private val notificationManager: NotificationManager
        get() = getSystemService(NotificationManager::class.java)

    private fun progressNotification(totalSeconds: Int, remainingSeconds: Int = totalSeconds): Notification {
        val minutes = remainingSeconds / 60
        val seconds = remainingSeconds % 60
        return NotificationCompat.Builder(this, REST_TIMER_PROGRESS_CHANNEL_ID)
            .setContentTitle(if (betweenExercises) "Descanso entre ejercicios" else "Descanso entre series")
            .setContentText("%02d:%02d".format(minutes, seconds))
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppPendingIntent(this, OPEN_APP_REQUEST_CODE))
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancelar", cancelIntent())
            .build()
    }

    private fun doneNotification(): Notification =
        NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setContentTitle("¡Descanso terminado!")
            .setContentText(if (betweenExercises) "Es hora del siguiente ejercicio" else "Es hora de la siguiente serie")
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(this, OPEN_APP_REQUEST_CODE))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSilent(true) // el sonido/vibración los pone AudioAlertPlayer (foco de audio + ajustes)
            .build()

    /** Acción "Cancelar" de la notificación de progreso; tocar el cuerpo abre la app. */
    private fun cancelIntent(): PendingIntent = PendingIntent.getService(
        this,
        0,
        Intent(this, RestTimerService::class.java).setAction(ACTION_CANCEL),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    override fun onDestroy() {
        super.onDestroy()
        // También cubre la cancelación vía stopService (botón "Saltar"): sin esto el contador
        // quedaría publicado en la UI aunque el servicio ya no corre.
        restTimerController.updateRemaining(null)
        scope.cancel()
    }
}
