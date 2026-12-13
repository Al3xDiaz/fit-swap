package com.example.fitswap.timer

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.example.fitswap.R
import com.example.fitswap.domain.logic.CardioPhasePlanner
import com.example.fitswap.domain.logic.CardioSegment
import com.example.fitswap.domain.model.CardioPhase
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val CARDIO_PROGRESS_CHANNEL_ID = "cardio_timer_progress"
private const val PROGRESS_NOTIFICATION_ID = 2001
private const val ALERT_NOTIFICATION_ID = 2002
private const val MILESTONE_INTERVAL_SECONDS = 600 // 10 minutos (solo cardio libre, sin fases)
private const val WAKE_LOCK_TIMEOUT_MILLIS = 4 * 60 * 60 * 1000L
private const val OPEN_APP_REQUEST_CODE = 2
const val EXTRA_PHASE_KINDS = "phaseKinds"
const val EXTRA_PHASE_MINUTES = "phaseMinutes"

/**
 * Foreground service del timer de cardio, análogo a [RestTimerService] pero contando hacia
 * arriba desde 0 y con control manual (a diferencia del descanso, no se auto-inicia).
 *
 * Si el ejercicio trae fases (ver [CardioPhasePlanner]), la notificación persistente muestra la
 * fase actual, lo que queda de ella y la siguiente; al terminar CADA fase (y al terminar el
 * bloque) dispara un aviso con sonido propio y vibración vía [AudioAlertPlayer]. Sin fases
 * (cardio libre) avisa cada [MILESTONE_INTERVAL_SECONDS]. El tiempo se calcula con
 * `elapsedRealtime` (no contando ticks) y se mantiene un wake lock parcial mientras corre, para
 * que los avisos lleguen a tiempo con la pantalla apagada. El guardado real de la sesión lo hace
 * el ViewModel al tocar "Registrar sesión" — este service no persiste nada.
 */
@AndroidEntryPoint
class CardioTimerService : Service() {

    @Inject lateinit var cardioTimerController: AndroidCardioTimerController
    @Inject lateinit var audioAlertPlayer: AudioAlertPlayer

    private val scope = CoroutineScope(SupervisorJob())
    private var tickJob: Job? = null
    private var elapsedSeconds = 0
    private var baseElapsedSeconds = 0
    private var runStartRealtime = 0L
    private var schedule: List<CardioSegment> = emptyList()
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CARDIO_PAUSE -> pause()
            ACTION_CARDIO_RESUME -> resume()
            ACTION_CARDIO_STOP -> stopTimer()
            else -> start(intent)
        }
        return START_NOT_STICKY
    }

    private fun start(intent: Intent?) {
        val kinds = intent?.getStringArrayExtra(EXTRA_PHASE_KINDS)
        val minutes = intent?.getIntArrayExtra(EXTRA_PHASE_MINUTES)
        schedule = if (kinds != null && minutes != null && kinds.size == minutes.size) {
            CardioPhasePlanner.buildSchedule(kinds.indices.map { CardioPhase(kinds[it], minutes[it], 0) })
        } else {
            emptyList()
        }
        elapsedSeconds = 0
        baseElapsedSeconds = 0
        startForeground(PROGRESS_NOTIFICATION_ID, progressNotification(CardioTimerStatus.RUNNING))
        cardioTimerController.updateState(CardioTimerState(CardioTimerStatus.RUNNING, elapsedSeconds))
        runTickLoop()
    }

    private fun resume() {
        notificationManager.notify(PROGRESS_NOTIFICATION_ID, progressNotification(CardioTimerStatus.RUNNING))
        cardioTimerController.updateState(CardioTimerState(CardioTimerStatus.RUNNING, elapsedSeconds))
        runTickLoop()
    }

    private fun runTickLoop() {
        tickJob?.cancel()
        baseElapsedSeconds = elapsedSeconds
        runStartRealtime = SystemClock.elapsedRealtime()
        acquireWakeLock()
        tickJob = scope.launch {
            while (true) {
                delay(1_000)
                val previous = elapsedSeconds
                elapsedSeconds = baseElapsedSeconds + ((SystemClock.elapsedRealtime() - runStartRealtime) / 1000).toInt()
                cardioTimerController.updateState(CardioTimerState(CardioTimerStatus.RUNNING, elapsedSeconds))
                notificationManager.notify(PROGRESS_NOTIFICATION_ID, progressNotification(CardioTimerStatus.RUNNING))
                if (schedule.isNotEmpty()) {
                    // Si el sistema durmió la CPU y se saltó varias fases, se avisa de la última.
                    CardioPhasePlanner.changesBetween(schedule, previous, elapsedSeconds).lastOrNull()?.let { change ->
                        val (title, text) = CardioPhasePlanner.alertText(change)
                        notificationManager.notify(ALERT_NOTIFICATION_ID, alertNotification(title, text))
                        audioAlertPlayer.play(AlertKind.PHASE_CHANGE)
                    }
                } else if (CardioPhasePlanner.milestoneReached(schedule, previous, elapsedSeconds, MILESTONE_INTERVAL_SECONDS)) {
                    val minutes = elapsedSeconds / 60
                    notificationManager.notify(
                        ALERT_NOTIFICATION_ID,
                        alertNotification("$minutes min completados", "Sigue así — el timer sigue corriendo"),
                    )
                    audioAlertPlayer.play(AlertKind.MILESTONE)
                }
            }
        }
    }

    /** Pausa sin resetear [elapsedSeconds] ni quitar la notificación — solo detiene el conteo;
     * el service sigue en foreground (mismo criterio que el botón "Cancelar" del descanso, pero
     * acá "Pausar" no cierra la sesión, la deja retomable con "Reanudar"). Las fases también se
     * pausan: el tiempo de pausa no cuenta. */
    private fun pause() {
        tickJob?.cancel()
        releaseWakeLock()
        notificationManager.notify(PROGRESS_NOTIFICATION_ID, progressNotification(CardioTimerStatus.PAUSED))
        cardioTimerController.updateState(CardioTimerState(CardioTimerStatus.PAUSED, elapsedSeconds))
    }

    /** Detiene el timer pero conserva [elapsedSeconds] en el estado publicado — la pantalla lo
     * usa para habilitar "Registrar sesión" con la duración final; el próximo [start] sí resetea
     * a 0 para una sesión nueva. */
    private fun stopTimer() {
        tickJob?.cancel()
        releaseWakeLock()
        cardioTimerController.updateState(CardioTimerState(CardioTimerStatus.STOPPED, elapsedSeconds))
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "fitswap:cardio")
            .also { it.acquire(WAKE_LOCK_TIMEOUT_MILLIS) }
    }

    private fun releaseWakeLock() {
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
    }

    private val notificationManager: NotificationManager
        get() = getSystemService(NotificationManager::class.java)

    private fun progressNotification(status: CardioTimerStatus): Notification {
        val total = "%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60)
        val phaseStatus = CardioPhasePlanner.statusAt(schedule, elapsedSeconds)
        val paused = status == CardioTimerStatus.PAUSED
        val title: String
        val text: String
        when {
            phaseStatus != null -> {
                val r = phaseStatus.remainingSeconds
                title = (if (paused) "En pausa · " else "") +
                    (if (schedule.size > 1) "Fase ${phaseStatus.current.index + 1} de ${schedule.size} · " else "") +
                    "${phaseStatus.current.name} · quedan ${"%02d:%02d".format(r / 60, r % 60)}"
                text = phaseStatus.next?.let { "Siguiente: ${it.name} (${CardioPhasePlanner.durationLabel(it.durationSeconds)})" }
                    ?: "Última fase — ${phaseStatus.current.hint}"
            }
            schedule.isNotEmpty() -> {
                title = if (paused) "Cardio en pausa" else "Bloque completado"
                text = "Detén el timer para registrar la sesión"
            }
            else -> {
                title = if (paused) "Cardio en pausa" else "Cardio en curso"
                text = total
            }
        }
        val builder = NotificationCompat.Builder(this, CARDIO_PROGRESS_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSubText(if (schedule.isNotEmpty()) "Total $total" else null)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppPendingIntent(this, OPEN_APP_REQUEST_CODE))
        if (paused) {
            builder.addAction(android.R.drawable.ic_media_play, "Reanudar", actionIntent(ACTION_CARDIO_RESUME))
        } else {
            builder.addAction(android.R.drawable.ic_media_pause, "Pausar", actionIntent(ACTION_CARDIO_PAUSE))
        }
        builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Detener", actionIntent(ACTION_CARDIO_STOP))
        return builder.build()
    }

    /** Aviso visible; el sonido y la vibración los pone [AudioAlertPlayer]. */
    private fun alertNotification(title: String, text: String): Notification =
        NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(this, OPEN_APP_REQUEST_CODE))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSilent(true)
            .build()

    /** Acciones "Pausar"/"Reanudar"/"Detener" de la notificación de progreso; tocar el cuerpo abre la app. */
    private fun actionIntent(action: String): PendingIntent = PendingIntent.getService(
        this,
        action.hashCode(),
        Intent(this, CardioTimerService::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    override fun onDestroy() {
        super.onDestroy()
        releaseWakeLock()
        scope.cancel()
    }
}
