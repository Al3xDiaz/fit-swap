package com.example.fitswap.domain.logic

/** Segmento de la barra de la notificación (una fase), con su color ARGB. */
data class NotificationSegment(val lengthSeconds: Int, val color: Int)

/**
 * Contenido (puro, sin Android) de la notificación de progreso del cardio. Lo consume
 * `CardioNotificationFactory`, que lo traduce a `NotificationCompat` (todas las versiones) o a
 * `Notification.ProgressStyle` (Android 16+).
 */
data class CardioNotificationContent(
    val title: String,
    val text: String,
    val subText: String? = null,
    /** Texto corto del chip de Live Updates (Android 16+), p. ej. "03:20" o "4 s". */
    val shortCriticalText: String? = null,
    /** Barra de la fase actual (compat): [phaseProgressMax] 0 = sin barra. */
    val phaseProgressMax: Int = 0,
    val phaseProgress: Int = 0,
    /** Barra del bloque completo con un segmento por fase (ProgressStyle, Android 16+). */
    val segments: List<NotificationSegment> = emptyList(),
    val blockProgress: Int = 0,
    /** Cronómetro ascendente del sistema (solo cardio libre corriendo); [elapsedSeconds] fija su base. */
    val chronometer: Boolean = false,
    val elapsedSeconds: Int = 0,
    val paused: Boolean = false,
    /** Durante la gracia no hay Pausar/Reanudar: solo "Cancelar". */
    val grace: Boolean = false,
) {
    companion object {
        const val SOFT_COLOR = 0xFF1E88E5.toInt()
        const val HARD_COLOR = 0xFFF4511E.toInt()
        const val RECOVERY_COLOR = 0xFF43A047.toInt()

        fun colorOf(kind: String): Int = when (CardioPhaseDisplays.toneOf(kind)) {
            CardioTone.SOFT -> SOFT_COLOR
            CardioTone.HARD -> HARD_COLOR
            CardioTone.RECOVERY, CardioTone.DONE -> RECOVERY_COLOR
        }

        private fun clock(seconds: Int): String {
            val s = seconds.coerceAtLeast(0)
            return "%02d:%02d".format(s / 60, s % 60)
        }

        fun grace(remaining: Int, total: Int = CardioTimerEngine.GRACE_SECONDS) = CardioNotificationContent(
            title = "Cardio · Prepárate",
            text = "Empieza en $remaining s",
            shortCriticalText = "$remaining s",
            phaseProgressMax = total,
            phaseProgress = (total - remaining).coerceIn(0, total),
            grace = true,
        )

        fun of(
            engineRunning: Boolean,
            elapsedSeconds: Int,
            schedule: List<CardioSegment>,
        ): CardioNotificationContent {
            val paused = !engineRunning
            val prefix = if (paused) "En pausa · " else ""
            val total = clock(elapsedSeconds)
            val status = CardioPhasePlanner.statusAt(schedule, elapsedSeconds)
            val segments = schedule.map { NotificationSegment(it.durationSeconds, colorOf(it.kind)) }
            val blockProgress = elapsedSeconds.coerceIn(0, segments.sumOf { it.lengthSeconds })
            return when {
                status != null -> {
                    val current = status.current
                    val label = (if (schedule.size > 1) "Fase ${current.index + 1} de ${schedule.size} · " else "") + current.name
                    CardioNotificationContent(
                        title = prefix + label,
                        text = "Quedan ${clock(status.remainingSeconds)}" + (status.next?.let {
                            " · Sigue: ${it.name} (${CardioPhasePlanner.durationLabel(it.durationSeconds)})"
                        } ?: " · ${current.hint}"),
                        subText = "Total $total",
                        shortCriticalText = clock(status.remainingSeconds),
                        phaseProgressMax = current.durationSeconds,
                        phaseProgress = (elapsedSeconds - current.startSecond).coerceIn(0, current.durationSeconds),
                        segments = segments,
                        blockProgress = blockProgress,
                        elapsedSeconds = elapsedSeconds,
                        paused = paused,
                    )
                }
                schedule.isNotEmpty() -> CardioNotificationContent(
                    title = if (paused) "Cardio en pausa" else "Bloque completado",
                    text = "Detén el timer para registrar la sesión",
                    subText = "Total $total",
                    shortCriticalText = total,
                    phaseProgressMax = 1,
                    phaseProgress = 1,
                    segments = segments,
                    blockProgress = blockProgress,
                    elapsedSeconds = elapsedSeconds,
                    paused = paused,
                )
                else -> CardioNotificationContent(
                    title = if (paused) "Cardio en pausa" else "Cardio en curso",
                    text = total,
                    // Corriendo: sin texto fijo, el chip muestra el cronómetro vivo del sistema.
                    shortCriticalText = if (paused) total else null,
                    chronometer = !paused,
                    elapsedSeconds = elapsedSeconds,
                    paused = paused,
                )
            }
        }
    }
}
