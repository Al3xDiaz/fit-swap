package com.example.fitswap.domain.logic

import com.example.fitswap.domain.model.CardioPhase

/** Un tramo del bloque de cardio, con inicio y fin en segundos desde que arrancó el timer. */
data class CardioSegment(
    val index: Int,
    val kind: String,
    val startSecond: Int,
    val durationSeconds: Int,
    val isLast: Boolean,
) {
    val endSecond: Int get() = startSecond + durationSeconds
    val name: String get() = CardioPhasePlanner.nameOf(kind)
    /** Indicación breve de qué hacer en este tramo. */
    val hint: String get() = CardioPhasePlanner.hintOf(kind, isLast)
}

/** Dónde está el usuario dentro del bloque en un instante dado. */
data class CardioPhaseStatus(
    val current: CardioSegment,
    val next: CardioSegment?,
    val remainingSeconds: Int,
)

/** Fase que acaba de terminar entre dos instantes (para disparar el aviso). */
data class CardioPhaseChange(val finished: CardioSegment, val next: CardioSegment?)

/**
 * Lógica pura (sin Android) de las fases del cardio por intervalos: convierte la lista de
 * [CardioPhase] en una agenda de tramos y responde "¿en qué fase estoy a los N segundos?" y
 * "¿qué fase terminó entre dos instantes?".
 */
object CardioPhasePlanner {

    fun buildSchedule(phases: List<CardioPhase>): List<CardioSegment> {
        val valid = phases.filter { it.min > 0 }
        var start = 0
        return valid.mapIndexed { i, phase ->
            val seconds = phase.min * 60
            CardioSegment(i, phase.phase, start, seconds, isLast = i == valid.lastIndex).also { start += seconds }
        }
    }

    /** Estado en [elapsedSeconds]; nulo si la agenda está vacía o el bloque ya terminó. */
    fun statusAt(schedule: List<CardioSegment>, elapsedSeconds: Int): CardioPhaseStatus? {
        val t = elapsedSeconds.coerceAtLeast(0)
        val current = schedule.firstOrNull { t < it.endSecond } ?: return null
        return CardioPhaseStatus(current, schedule.getOrNull(current.index + 1), current.endSecond - t)
    }

    /** `true` si el bloque completo ya terminó en [elapsedSeconds]. */
    fun isFinished(schedule: List<CardioSegment>, elapsedSeconds: Int): Boolean =
        schedule.isNotEmpty() && elapsedSeconds >= schedule.last().endSecond

    /**
     * Fases cuyo final cae en (fromSeconds, toSeconds], en orden. Normalmente una sola; si el
     * dispositivo estuvo dormido y se saltó varias, devuelve todas (el llamador avisa de la última).
     */
    fun changesBetween(schedule: List<CardioSegment>, fromSeconds: Int, toSeconds: Int): List<CardioPhaseChange> =
        schedule.filter { it.endSecond > fromSeconds && it.endSecond <= toSeconds }
            .map { CardioPhaseChange(it, schedule.getOrNull(it.index + 1)) }

    /**
     * Recordatorio de [intervalSeconds] (10 min): solo en cardio lineal. Con fases (schedule no
     * vacío) siempre es `false`; ahí avisa únicamente el cambio de fase.
     */
    fun milestoneReached(
        schedule: List<CardioSegment>,
        previousSeconds: Int,
        currentSeconds: Int,
        intervalSeconds: Int = 600,
    ): Boolean = schedule.isEmpty() && currentSeconds / intervalSeconds > previousSeconds / intervalSeconds

    fun nameOf(kind: String): String = when (kind) {
        "warmup" -> "Calentamiento"
        "easy" -> "Suave"
        "high" -> "Exigente"
        "recovery" -> "Recuperación"
        else -> kind.replaceFirstChar { it.uppercase() }
    }

    fun hintOf(kind: String, isLast: Boolean): String = when (kind) {
        "warmup" -> "Calienta con suavidad"
        "easy" -> "Calienta las articulaciones"
        "high" -> "Exigente: casi corriendo"
        "recovery" -> if (isLast) "Descanso antes de terminar" else "Recupera el aire"
        else -> ""
    }

    /** "5 min" / "1 min 30 s" legible para pantalla y notificaciones. */
    fun durationLabel(seconds: Int): String {
        val m = seconds / 60
        val s = seconds % 60
        return when {
            m == 0 -> "$s s"
            s == 0 -> "$m min"
            else -> "$m min $s s"
        }
    }

    /** Título y texto del aviso al terminar [change]. */
    fun alertText(change: CardioPhaseChange): Pair<String, String> {
        val finished = change.finished
        val next = change.next
        return if (next == null) {
            val title = if (finished.kind == "warmup") "¡Calentamiento terminado!" else "¡Cardio terminado!"
            title to "Completaste el bloque. Puedes detener el timer y registrar la sesión."
        } else {
            "Ahora: ${next.name} (${durationLabel(next.durationSeconds)})" to
                "Terminó ${finished.name.lowercase()}. ${next.hint}."
        }
    }
}
