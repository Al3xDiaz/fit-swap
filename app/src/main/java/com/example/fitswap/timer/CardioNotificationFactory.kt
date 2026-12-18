package com.example.fitswap.timer

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.example.fitswap.R
import com.example.fitswap.domain.logic.CardioNotificationContent

private const val OPEN_APP_REQUEST_CODE = 2

/**
 * Construye la notificación persistente del cardio: una tarjeta coloreada por etapa (todas las
 * versiones de Android), categoría cronómetro, siempre pública, `ongoing`, `onlyAlertOnce`, con barra simple de la fase y
 * las acciones Pausar/Reanudar/Detener (o Cancelar durante la gracia).
 *
 * El texto no lo colorea el sistema: con acento (etapa corriendo) se usa un contenido propio
 * ([R.layout.notification_cardio]) con TextViews blancos explícitos sobre `DecoratedCustomViewStyle`,
 * porque en One UI el contraste automático de las notificaciones colorizadas dejaba el texto
 * ilegible. Además lleva una versión pública (`setPublicVersion`) con la etapa y el tiempo.
 */
class CardioNotificationFactory(
    private val context: Context,
    private val channelId: String = CARDIO_PROGRESS_CHANNEL_ID,
) {
    fun build(content: CardioNotificationContent, nowMillis: Long = System.currentTimeMillis()): Notification =
        builder(content, nowMillis)
            .setContentIntent(openAppPendingIntent(context, OPEN_APP_REQUEST_CODE))
            .also { b -> actionSpecs(content).forEach { b.addAction(it.icon, it.title, cardioActionIntent(context, it.action)) } }
            // Versión pública: la usa el sistema si oculta el contenido en el bloqueo. Misma etapa y tiempo.
            .setPublicVersion(builder(content, nowMillis).build())
            .build()

    private fun builder(content: CardioNotificationContent, nowMillis: Long): NotificationCompat.Builder {
        val builder = NotificationCompat.Builder(context, channelId)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        // Fondo del color de la etapa (acentos oscuros, >= 4,5:1 con blanco) y texto blanco propio.
        content.accentColor?.let {
            builder.setColor(it).setColorized(true)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(contentView(content))
        }
        if (content.phaseProgressMax > 0) builder.setProgress(content.phaseProgressMax, content.phaseProgress, false)
        if (content.chronometer) {
            builder.setShowWhen(true).setUsesChronometer(true).setWhen(nowMillis - content.elapsedSeconds * 1000L)
        } else {
            builder.setShowWhen(false)
        }
        return builder
    }

    private fun contentView(content: CardioNotificationContent) =
        RemoteViews(context.packageName, R.layout.notification_cardio).apply {
            setTextViewText(R.id.cardio_notification_title, content.title)
            setTextViewText(R.id.cardio_notification_text, content.text)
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
