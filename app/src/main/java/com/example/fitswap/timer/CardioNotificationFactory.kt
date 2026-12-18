package com.example.fitswap.timer

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import com.example.fitswap.BuildConfig
import com.example.fitswap.R
import com.example.fitswap.data.debug.DebugFlags
import com.example.fitswap.domain.logic.CardioNotificationStyle
import com.example.fitswap.domain.logic.CardioNotificationContent

private const val OPEN_APP_REQUEST_CODE = 2

/** Primera versión de Android con `Notification.ProgressStyle` y Live Updates (Android 16). */
internal const val LIVE_UPDATES_SDK = 36

/**
 * Construye la notificación persistente del cardio. Siempre es pública (se ve el contenido en la
 * pantalla de bloqueo), `ongoing`, `onlyAlertOnce`, con barra de la fase y las acciones
 * Pausar/Reanudar/Detener (o Cancelar durante la gracia). En Android 16+ ([sdkInt] >= 36) usa
 * `Notification.ProgressStyle` (un segmento por fase) y pide la promoción a Live Update si el
 * usuario no la desactivó; androidx.core 1.10 no expone esas APIs, así que ese camino usa
 * `Notification.Builder` directo y vive en [CardioNotificationApi36] (no se carga en < 36).
 */
class CardioNotificationFactory(
    private val context: Context,
    private val channelId: String = CARDIO_PROGRESS_CHANNEL_ID,
    private val sdkInt: Int = Build.VERSION.SDK_INT,
    private val isDebug: Boolean = BuildConfig.DEBUG,
    /** Se lee en cada `build` (SharedPreferences está en memoria), así el cambio aplica al siguiente re-post. */
    private val colorizedFlag: () -> Boolean = { isDebug && DebugFlags.isCardioNotificationColorized(context) },
) {
    // [sdkInt] es inyectable (para probar), así que lint no reconoce el chequeo de versión.
    @SuppressLint("NewApi")
    fun build(content: CardioNotificationContent, nowMillis: Long = System.currentTimeMillis()): Notification =
        when (CardioNotificationStyle.choose(sdkInt, isDebug && colorizedFlag(), isDebug)) {
            CardioNotificationStyle.LIVE_UPDATE -> CardioNotificationApi36.build(context, channelId, content, nowMillis)
            // Camino de prueba (solo debug): fondo coloreado sin ProgressStyle ni promoción.
            CardioNotificationStyle.COLORIZED, CardioNotificationStyle.COMPAT -> buildCompat(content, nowMillis)
        }

    private fun buildCompat(content: CardioNotificationContent, nowMillis: Long): Notification {
        val builder = NotificationCompat.Builder(context, channelId)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openAppPendingIntent(context, OPEN_APP_REQUEST_CODE))
        // Aquí sí se colorea el fondo: los acentos son oscuros (>= 4,5:1 con texto blanco).
        content.accentColor?.let { builder.setColor(it).setColorized(true) }
        if (content.phaseProgressMax > 0) builder.setProgress(content.phaseProgressMax, content.phaseProgress, false)
        if (content.chronometer) {
            builder.setShowWhen(true).setUsesChronometer(true).setWhen(nowMillis - content.elapsedSeconds * 1000L)
        } else {
            builder.setShowWhen(false)
        }
        actionSpecs(content).forEach { builder.addAction(it.icon, it.title, cardioActionIntent(context, it.action)) }
        return builder.build()
    }
}

internal data class CardioActionSpec(val icon: Int, val title: String, val action: String)

internal fun actionSpecs(content: CardioNotificationContent): List<CardioActionSpec> = when {
    content.grace -> listOf(
        CardioActionSpec(android.R.drawable.ic_menu_close_clear_cancel, "Cancelar", ACTION_CARDIO_CANCEL),
    )
    content.paused -> listOf(
        CardioActionSpec(android.R.drawable.ic_media_play, "Reanudar", ACTION_CARDIO_RESUME),
        CardioActionSpec(android.R.drawable.ic_menu_close_clear_cancel, "Detener", ACTION_CARDIO_STOP),
    )
    else -> listOf(
        CardioActionSpec(android.R.drawable.ic_media_pause, "Pausar", ACTION_CARDIO_PAUSE),
        CardioActionSpec(android.R.drawable.ic_menu_close_clear_cancel, "Detener", ACTION_CARDIO_STOP),
    )
}

internal fun cardioActionIntent(context: Context, action: String): PendingIntent = PendingIntent.getService(
    context,
    action.hashCode(),
    Intent(context, CardioTimerService::class.java).setAction(action),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)

/** Camino Android 16+: aislado en su propio objeto para que en < 36 nunca se carguen sus clases. */
@RequiresApi(LIVE_UPDATES_SDK)
internal object CardioNotificationApi36 {
    fun build(context: Context, channelId: String, content: CardioNotificationContent, nowMillis: Long): Notification {
        val builder = Notification.Builder(context, channelId)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_WORKOUT)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openAppPendingIntent(context, OPEN_APP_REQUEST_CODE))
        // Solo setColor (tinte de icono, nombre y acciones): una notificación colorizada no puede
        // promoverse a Live Update y el fondo coloreado taparía los segmentos de la barra.
        content.accentColor?.let { builder.setColor(it) }
        content.shortCriticalText?.let { builder.setShortCriticalText(it) }
        if (content.chronometer) {
            builder.setShowWhen(true).setUsesChronometer(true).setWhen(nowMillis - content.elapsedSeconds * 1000L)
        } else {
            builder.setShowWhen(false)
        }
        when {
            content.segments.isNotEmpty() -> builder.setStyle(
                Notification.ProgressStyle()
                    .setStyledByProgress(false)
                    .setProgressSegments(
                        content.segments.map { Notification.ProgressStyle.Segment(it.lengthSeconds).setColor(it.color) },
                    )
                    .setProgress(content.blockProgress),
            )
            content.phaseProgressMax > 0 -> builder.setProgress(content.phaseProgressMax, content.phaseProgress, false)
        }
        actionSpecs(content).forEach {
            builder.addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(context, it.icon), it.title, cardioActionIntent(context, it.action),
                ).build(),
            )
        }
        // Si el usuario desactivó las notificaciones promovidas, queda como notificación normal.
        if (context.getSystemService(NotificationManager::class.java).canPostPromotedNotifications()) {
            // `setRequestPromotedOngoing` solo existe desde 36.1; el extra equivale y funciona en 36.0.
            builder.addExtras(Bundle().apply { putBoolean(Notification.EXTRA_REQUEST_PROMOTED_ONGOING, true) })
        }
        return builder.build()
    }
}
