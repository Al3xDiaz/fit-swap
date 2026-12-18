package com.example.fitswap.timer

import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.example.fitswap.domain.logic.CardioEngineEvent
import com.example.fitswap.domain.logic.CardioEnginePhase
import com.example.fitswap.domain.logic.CardioNotificationContent
import com.example.fitswap.domain.logic.CardioTimerEngine
import com.example.fitswap.R
import com.example.fitswap.domain.logic.CardioPhasePlanner
import com.example.fitswap.domain.model.CardioPhase
import com.example.fitswap.domain.model.DEFAULT_CARDIO_GRACE_SECONDS
import com.example.fitswap.data.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val GRACE_SETTING_TIMEOUT_MILLIS = 1_500L

const val CARDIO_PROGRESS_CHANNEL_ID = "cardio_timer_progress_v2"
private const val PROGRESS_NOTIFICATION_ID = 2001
private const val ALERT_NOTIFICATION_ID = 2002
private const val TICK_POLL_MILLIS = 200L
private const val WAKE_LOCK_TIMEOUT_MILLIS = 4 * 60 * 60 * 1000L
private const val OPEN_APP_REQUEST_CODE = 2
const val EXTRA_PHASE_KINDS = "phaseKinds"
const val EXTRA_PHASE_MINUTES = "phaseMinutes"

/**
 * Foreground service del timer de cardio, análogo a [RestTimerService] pero contando hacia
 * arriba desde 0 y con control manual (a diferencia del descanso, no se auto-inicia).
 *
 * Al iniciar hay una gracia configurable (ajuste `cardioGraceSeconds`, 0 = sin gracia y arranca
 * directo; estado GRACE, un pitido por segundo y otro distinto al empezar):
 * el servicio ya está en primer plano y con wake lock desde el primer segundo, pero esos segundos no
 * suman al tiempo ni a las fases; al reanudar tras una pausa no hay gracia. La lógica de tiempos
 * vive en [CardioTimerEngine] (pura, probada en JVM con reloj virtual).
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
    @Inject lateinit var settingsRepository: SettingsRepository

    private val scope = CoroutineScope(SupervisorJob())
    private val engine = CardioTimerEngine()
    private val notificationFactory by lazy { CardioNotificationFactory(this) }
    private var tickJob: Job? = null
    private var lastPublished: CardioTimerState? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CARDIO_PAUSE -> pause()
            ACTION_CARDIO_RESUME -> resume()
            ACTION_CARDIO_STOP -> stopTimer()
            ACTION_CARDIO_CANCEL -> cancelGrace()
            else -> start(intent)
        }
        return START_NOT_STICKY
    }

    private fun start(intent: Intent?) {
        val kinds = intent?.getStringArrayExtra(EXTRA_PHASE_KINDS)
        val minutes = intent?.getIntArrayExtra(EXTRA_PHASE_MINUTES)
        val schedule = if (kinds != null && minutes != null && kinds.size == minutes.size) {
            CardioPhasePlanner.buildSchedule(kinds.indices.map { CardioPhase(kinds[it], minutes[it], 0) })
        } else {
            emptyList()
        }
        scope.launch {
            // La gracia se lee en CADA inicio (no se cachea): el ajuste puede haber cambiado.
            // Con tope de 1,5 s: Android exige llamar a startForeground() poco después de
            // startForegroundService(), así que una lectura lenta no puede retrasarlo.
            val graceSeconds = runCatching {
                kotlinx.coroutines.withTimeoutOrNull(GRACE_SETTING_TIMEOUT_MILLIS) {
                    settingsRepository.observeSettings().first().cardioGraceSeconds
                }
            }.getOrNull() ?: DEFAULT_CARDIO_GRACE_SECONDS
            val events = engine.start(schedule, SystemClock.elapsedRealtime(), graceSeconds)
            // Primer plano y wake lock desde el primer segundo (de gracia, o de cardio con 0).
            startForeground(PROGRESS_NOTIFICATION_ID, progressNotification())
            acquireWakeLock()
            publish(force = true)
            handle(events)
            runTickLoop()
        }
    }

    private fun resume() {
        engine.resume(SystemClock.elapsedRealtime())
        acquireWakeLock()
        publish(force = true)
        runTickLoop()
    }

    private fun runTickLoop() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (true) {
                delay(TICK_POLL_MILLIS)
                val events = engine.tick(SystemClock.elapsedRealtime())
                publish(force = false)
                handle(events)
            }
        }
    }

    /** Publica el estado y refresca la notificación solo cuando cambió (el loop sondea cada 200 ms). */
    private fun publish(force: Boolean) {
        val state = CardioTimerState(
            status = when (engine.phase) {
                CardioEnginePhase.STOPPED -> CardioTimerStatus.STOPPED
                CardioEnginePhase.GRACE -> CardioTimerStatus.GRACE
                CardioEnginePhase.RUNNING -> CardioTimerStatus.RUNNING
                CardioEnginePhase.PAUSED -> CardioTimerStatus.PAUSED
            },
            elapsedSeconds = engine.elapsedSeconds,
            graceSecondsRemaining = engine.graceRemaining,
        )
        if (!force && state == lastPublished) return
        lastPublished = state
        cardioTimerController.updateState(state)
        if (state.status != CardioTimerStatus.STOPPED) {
            notificationManager.notify(PROGRESS_NOTIFICATION_ID, progressNotification())
        }
    }

    private fun handle(events: List<CardioEngineEvent>) {
        events.forEach { event ->
            when (event) {
                is CardioEngineEvent.GraceTick -> scope.launch { audioAlertPlayer.play(AlertKind.GRACE_TICK) }
                CardioEngineEvent.GraceFinished -> scope.launch { audioAlertPlayer.play(AlertKind.PHASE_CHANGE) }
                is CardioEngineEvent.PhaseChanged -> {
                    val (title, text) = CardioPhasePlanner.alertText(event.change)
                    notificationManager.notify(ALERT_NOTIFICATION_ID, alertNotification(title, text))
                    scope.launch { audioAlertPlayer.play(AlertKind.PHASE_CHANGE) }
                }
                is CardioEngineEvent.Milestone -> {
                    notificationManager.notify(
                        ALERT_NOTIFICATION_ID,
                        alertNotification("${event.minutes} min completados", "Sigue así — el timer sigue corriendo"),
                    )
                    scope.launch { audioAlertPlayer.play(AlertKind.MILESTONE) }
                }
            }
        }
    }

    /** Pausa sin resetear el tiempo ni quitar la notificación — solo detiene el conteo; el
     * service sigue en foreground y "Reanudar" retoma sin cuenta atrás. Las fases también se
     * pausan: el tiempo de pausa no cuenta. */
    private fun pause() {
        tickJob?.cancel()
        val events = engine.pause(SystemClock.elapsedRealtime())
        releaseWakeLock()
        publish(force = true)
        handle(events)
    }

    /** Cancela la cuenta atrás de gracia: nada se registra y vuelve al estado detenido. */
    private fun cancelGrace() {
        if (!engine.cancelGrace()) return
        tickJob?.cancel()
        releaseWakeLock()
        publish(force = true)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /** Detiene el timer pero conserva el tiempo en el estado publicado — la pantalla lo usa para
     * habilitar "Registrar sesión" con la duración final; el próximo [start] resetea a 0. */
    private fun stopTimer() {
        tickJob?.cancel()
        engine.stop(SystemClock.elapsedRealtime())
        releaseWakeLock()
        publish(force = true)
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

    private fun progressNotification(): Notification {
        val content = if (engine.phase == CardioEnginePhase.GRACE) {
            CardioNotificationContent.grace(engine.graceRemaining, engine.graceSeconds)
        } else {
            CardioNotificationContent.of(engine.phase == CardioEnginePhase.RUNNING, engine.elapsedSeconds, engine.schedule)
        }
        return notificationFactory.build(content)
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

    override fun onDestroy() {
        super.onDestroy()
        releaseWakeLock()
        scope.cancel()
    }
}
