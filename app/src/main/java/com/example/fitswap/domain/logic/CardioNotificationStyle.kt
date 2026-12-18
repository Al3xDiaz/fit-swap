package com.example.fitswap.domain.logic

/** Estilo de la notificación del cardio. */
enum class CardioNotificationStyle {
    /** `NotificationCompat` con fondo coloreado por etapa y barra simple (Android < 36). */
    COMPAT,

    /** `Notification.ProgressStyle` + solicitud de promoción a Live Update (Android 16+). */
    LIVE_UPDATE,

    /** Android 16+ con fondo coloreado y barra simple, sin Live Update (solo prueba en debug). */
    COLORIZED,
    ;

    companion object {
        const val LIVE_UPDATES_MIN_SDK = 36

        /** El flag de prueba solo cuenta en builds debug; en release se ignora. */
        fun choose(sdkInt: Int, colorizedFlag: Boolean, isDebug: Boolean): CardioNotificationStyle = when {
            sdkInt < LIVE_UPDATES_MIN_SDK -> COMPAT
            colorizedFlag && isDebug -> COLORIZED
            else -> LIVE_UPDATE
        }
    }
}
