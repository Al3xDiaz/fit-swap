package com.example.fitswap.domain.logic

/**
 * Contenido (puro, sin Android) de la notificación de progreso del cardio. Lo consume
 * `CardioNotificationFactory`, que lo traduce a `NotificationCompat`.
 *
 * Diseño deliberadamente mínimo: el título es la etapa (nombre corto + índice, p. ej.
 * "Exigente · 2/5") y el cuerpo solo el tiempo ("mm:ss"). La etapa se distingue además por
 * [accentColor] (azul suave / rojo-naranja exigente / verde recuperación); sin líneas de total,
 * "Sigue:" ni subtexto.
 */
data class CardioNotificationContent(
    val title: String,
    val text: String,
    /** Barra de la fase actual (compat): [phaseProgressMax] 0 = sin barra. */
    val phaseProgressMax: Int = 0,
    val phaseProgress: Int = 0,
    /** Cronómetro ascendente del sistema (solo cardio libre corriendo); [elapsedSeconds] fija su base. */
    val chronometer: Boolean = false,
    val elapsedSeconds: Int = 0,
    val paused: Boolean = false,
    /** Durante la gracia no hay Pausar/Reanudar: solo "Cancelar". */
    val grace: Boolean = false,
    /**
     * Color ARGB de la etapa actual (oscuro, con contraste >= 4,5:1 frente a texto blanco) o nulo
     * (gracia, pausa, cardio libre y bloque terminado: notificación neutra).
     */
    val accentColor: Int? = null,
) {
    companion object {
        /** Color de la notificación (variante oscura de [CardioPhaseDisplays.colors], legible con texto blanco). */
        fun accentOf(kind: String): Int =
            CardioPhaseDisplays.colors(CardioPhaseDisplays.toneOf(kind), dark = false).accent.toInt()

        private fun clock(seconds: Int): String {
            val s = seconds.coerceAtLeast(0)
            return "%02d:%02d".format(s / 60, s % 60)
        }

        fun grace(remaining: Int, total: Int = CardioTimerEngine.GRACE_SECONDS) = CardioNotificationContent(
            title = "Prepárate",
            text = "Empieza en $remaining s",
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
            val status = CardioPhasePlanner.statusAt(schedule, elapsedSeconds)
            return when {
                status != null -> {
                    val current = status.current
                    CardioNotificationContent(
                        title = current.name + if (schedule.size > 1) " · ${current.index + 1}/${schedule.size}" else "",
                        text = prefix + clock(status.remainingSeconds),
                        phaseProgressMax = current.durationSeconds,
                        phaseProgress = (elapsedSeconds - current.startSecond).coerceIn(0, current.durationSeconds),
                        elapsedSeconds = elapsedSeconds,
                        paused = paused,
                        accentColor = if (paused) null else accentOf(current.kind),
                    )
                }
                schedule.isNotEmpty() -> CardioNotificationContent(
                    title = "Bloque completado",
                    text = prefix + "Detén el timer para registrar",
                    phaseProgressMax = 1,
                    phaseProgress = 1,
                    elapsedSeconds = elapsedSeconds,
                    paused = paused,
                )
                else -> CardioNotificationContent(
                    title = "Cardio",
                    text = prefix + clock(elapsedSeconds),
                    chronometer = !paused,
                    elapsedSeconds = elapsedSeconds,
                    paused = paused,
                )
            }
        }
    }
}
