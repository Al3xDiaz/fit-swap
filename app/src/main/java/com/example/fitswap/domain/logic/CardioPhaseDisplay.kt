package com.example.fitswap.domain.logic

/** Familia de color de una fase: ritmo suave = azul, exigente = rojo/naranja, recuperación = verde. */
enum class CardioTone { SOFT, HARD, RECOVERY, DONE }

/** Colores ARGB (`0xAARRGGBB`) de una familia: [accent] para texto y barra, [container] para el fondo de la tarjeta. */
data class CardioToneColors(val accent: Long, val container: Long)

/** Estado de una etapa en la tira de progreso del bloque. */
enum class CardioStageState { COMPLETED, CURRENT, FUTURE }

/** Una etapa (fase) del bloque para la tira: su tono y si ya pasó, es la actual o falta. */
data class CardioStage(val tone: CardioTone, val state: CardioStageState, val name: String)

/**
 * Lo que la pantalla de cardio con fases muestra en un instante: el reloj grande es la cuenta
 * regresiva de la FASE actual; el bloque completo va en [blockLabel].
 */
data class CardioPhaseDisplay(
    val title: String,
    val hint: String,
    val tone: CardioTone,
    /** Segundos que quedan de la fase actual (0 con el bloque terminado). */
    val clockSeconds: Int,
    val clockLabel: String,
    /** Avance de la fase actual, 0..1 (1 con el bloque terminado). */
    val progress: Float,
    val blockRemainingSeconds: Int,
    val blockTotalSeconds: Int,
    /** Ej. "Restan 14:20 de 19:00". */
    val blockLabel: String,
    /** Ej. "Siguiente: Exigente (4 min)"; nulo en la última fase o con el bloque terminado. */
    val nextLabel: String?,
    val finished: Boolean,
    /** Fase actual 1-based (= [phaseTotal] con el bloque terminado); 0 si no hay agenda. */
    val phaseIndex: Int = 0,
    val phaseTotal: Int = 0,
    /** Una entrada por fase, en orden. */
    val stages: List<CardioStage> = emptyList(),
    /** "Fase 3 de 5"; nulo si el bloque tiene una sola fase (sería ruido) o terminó con 1 fase. */
    val stageLabel: String? = null,
    /** Descripción de accesibilidad, ej. "Fase 3 de 5: Recuperación"; nula con una sola fase. */
    val stageDescription: String? = null,
)

/**
 * Lógica pura (sin Android) de presentación del cardio con fases. El timer subyacente no cambia:
 * solo se reinterpreta el tiempo transcurrido sobre la agenda de [CardioPhasePlanner].
 */
object CardioPhaseDisplays {

    const val FINISHED_TITLE = "Bloque terminado"
    const val FINISHED_HINT = "Detén el timer y registra la sesión."

    /** "5:00", "14:20", "0:00" (minutos sin relleno; los negativos cuentan como 0). */
    fun formatClock(seconds: Int): String {
        val s = seconds.coerceAtLeast(0)
        return "%d:%02d".format(s / 60, s % 60)
    }

    fun toneOf(kind: String): CardioTone = when (kind) {
        "high" -> CardioTone.HARD
        "recovery" -> CardioTone.RECOVERY
        else -> CardioTone.SOFT // warmup, easy y desconocidas
    }

    /** Avance 0..1 de [segment] en [elapsedSeconds]; fuera del tramo se acota a 0 o 1. */
    fun phaseProgress(segment: CardioSegment, elapsedSeconds: Int): Float {
        if (segment.durationSeconds <= 0) return 1f
        return ((elapsedSeconds - segment.startSecond).toFloat() / segment.durationSeconds).coerceIn(0f, 1f)
    }

    fun phaseRemaining(segment: CardioSegment, elapsedSeconds: Int): Int =
        (segment.endSecond - elapsedSeconds.coerceAtLeast(0)).coerceIn(0, segment.durationSeconds)

    fun blockTotal(schedule: List<CardioSegment>): Int = schedule.lastOrNull()?.endSecond ?: 0

    fun blockRemaining(schedule: List<CardioSegment>, elapsedSeconds: Int): Int =
        (blockTotal(schedule) - elapsedSeconds.coerceAtLeast(0)).coerceAtLeast(0)

    fun blockLabel(remainingSeconds: Int, totalSeconds: Int): String =
        "Restan ${formatClock(remainingSeconds)} de ${formatClock(totalSeconds)}"

    /** "Fase 3 de 5". */
    fun stageLabel(index: Int, total: Int): String = "Fase $index de $total"

    /** Etapas de la tira: las anteriores a [currentIndex] (0-based) completas; con [finished] todas completas. */
    fun stagesOf(schedule: List<CardioSegment>, currentIndex: Int, finished: Boolean): List<CardioStage> =
        schedule.mapIndexed { i, seg ->
            val state = when {
                finished || i < currentIndex -> CardioStageState.COMPLETED
                i == currentIndex -> CardioStageState.CURRENT
                else -> CardioStageState.FUTURE
            }
            CardioStage(toneOf(seg.kind), state, seg.name)
        }

    /** Estado de presentación en [elapsedSeconds]; nulo en cardio libre (agenda vacía): ahí va el cronómetro simple. */
    fun at(schedule: List<CardioSegment>, elapsedSeconds: Int): CardioPhaseDisplay? {
        if (schedule.isEmpty()) return null
        val total = blockTotal(schedule)
        val remaining = blockRemaining(schedule, elapsedSeconds)
        val label = blockLabel(remaining, total)
        val status = CardioPhasePlanner.statusAt(schedule, elapsedSeconds)
        if (status == null) {
            return CardioPhaseDisplay(
                title = FINISHED_TITLE,
                hint = FINISHED_HINT,
                tone = CardioTone.DONE,
                clockSeconds = 0,
                clockLabel = formatClock(0),
                progress = 1f,
                blockRemainingSeconds = 0,
                blockTotalSeconds = total,
                blockLabel = label,
                nextLabel = null,
                finished = true,
                phaseIndex = schedule.size,
                phaseTotal = schedule.size,
                stages = stagesOf(schedule, schedule.size, true),
                stageLabel = if (schedule.size > 1) "Fases completadas: ${schedule.size} de ${schedule.size}" else null,
                stageDescription = if (schedule.size > 1) "Bloque terminado: ${schedule.size} de ${schedule.size} fases completas" else null,
            )
        }
        val current = status.current
        return CardioPhaseDisplay(
            title = current.name,
            hint = current.hint,
            tone = toneOf(current.kind),
            clockSeconds = status.remainingSeconds,
            clockLabel = formatClock(status.remainingSeconds),
            progress = phaseProgress(current, elapsedSeconds),
            blockRemainingSeconds = remaining,
            blockTotalSeconds = total,
            blockLabel = label,
            nextLabel = status.next?.let { "Siguiente: ${it.name} (${CardioPhasePlanner.durationLabel(it.durationSeconds)})" },
            finished = false,
            phaseIndex = current.index + 1,
            phaseTotal = schedule.size,
            stages = stagesOf(schedule, current.index, false),
            stageLabel = if (schedule.size > 1) stageLabel(current.index + 1, schedule.size) else null,
            stageDescription = if (schedule.size > 1) "${stageLabel(current.index + 1, schedule.size)}: ${current.name}" else null,
        )
    }

    /**
     * Colores por familia, con contraste ≥ 4,5:1 entre [CardioToneColors.accent] y
     * [CardioToneColors.container] en ambos temas (verificado en `CardioPhaseDisplayTest`).
     */
    fun colors(tone: CardioTone, dark: Boolean): CardioToneColors = if (dark) {
        when (tone) {
            CardioTone.SOFT -> CardioToneColors(0xFF90CAF9, 0xFF0D2A45)
            CardioTone.HARD -> CardioToneColors(0xFFFFAB91, 0xFF45201A)
            CardioTone.RECOVERY, CardioTone.DONE -> CardioToneColors(0xFFA5D6A7, 0xFF16331A)
        }
    } else {
        when (tone) {
            CardioTone.SOFT -> CardioToneColors(0xFF0D47A1, 0xFFE3F2FD)
            CardioTone.HARD -> CardioToneColors(0xFFBF360C, 0xFFFBE9E7)
            CardioTone.RECOVERY, CardioTone.DONE -> CardioToneColors(0xFF1B5E20, 0xFFE8F5E9)
        }
    }
}
