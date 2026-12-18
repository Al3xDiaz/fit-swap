package com.example.fitswap.timer

/** Tipo de descanso. Solo [BETWEEN_EXERCISES] sobrevive a la navegación entre ejercicios. */
enum class RestKind { SET, BETWEEN_EXERCISES }

/**
 * Estado (puro, sin Android) del descanso en curso que ve el globo flotante. [ownerExerciseId] es el
 * slot que lo arrancó; [lastSeenSeconds] el último valor publicado por el timer (permite distinguir
 * "llegó a cero" de "se canceló desde la notificación").
 */
data class RestSession(
    val kind: RestKind,
    val ownerExerciseId: String,
    val totalSeconds: Int,
    val lastSeenSeconds: Int? = null,
    val finished: Boolean = false,
    val bubbleHidden: Boolean = false,
)

/** Lo que dibuja el globo. [remainingSeconds] es 0 cuando [finished]. */
data class RestBubbleState(val kind: RestKind, val remainingSeconds: Int, val finished: Boolean)

/** Transiciones puras de [RestSession]; se prueban en JVM (ver `RestSessionsTest`). */
object RestSessions {
    /** Segundos que el globo muestra "¡Listo!" antes de ocultarse solo. */
    const val FINISHED_VISIBLE_MILLIS = 8_000L

    fun started(kind: RestKind, ownerExerciseId: String, totalSeconds: Int, remainingNow: Int?) =
        RestSession(kind, ownerExerciseId, totalSeconds, lastSeenSeconds = remainingNow)

    /** Aplica el valor publicado por el timer. Nulo tras haber corrido: llegó a cero (terminado) o
     * se canceló desde la notificación (se limpia la sesión). */
    fun onRemaining(session: RestSession?, remaining: Int?): RestSession? {
        session ?: return null
        if (remaining != null) {
            return session.copy(lastSeenSeconds = remaining, finished = remaining <= 0, bubbleHidden = false)
        }
        if (session.finished) return session
        val last = session.lastSeenSeconds ?: return session // el servicio aún no publicó nada
        return if (last <= 1) session.copy(finished = true) else null
    }

    /** Al entrar a un ejercicio: el descanso de serie/rápido de otro ejercicio se cancela; el de
     * entre ejercicios se conserva. */
    fun onExerciseEntered(session: RestSession?, exerciseId: String): RestSession? =
        if (session != null && session.kind == RestKind.SET && session.ownerExerciseId != exerciseId) null else session

    /** Cancela solo un descanso de serie (p. ej. al registrar calentamiento), no el de entre ejercicios. */
    fun cancelSetRest(session: RestSession?): RestSession? = if (session?.kind == RestKind.SET) null else session

    /** Fin del aviso "¡Listo!": el de serie desaparece; el de entre ejercicios solo oculta el globo
     * (la tarjeta "Siguiente ejercicio" sigue en su pantalla). */
    fun hideFinishedBubble(session: RestSession?): RestSession? = when {
        session == null || !session.finished -> session
        session.kind == RestKind.SET -> null
        else -> session.copy(bubbleHidden = true)
    }

    fun toBubble(session: RestSession?, remaining: Int?): RestBubbleState? {
        if (session == null || session.bubbleHidden) return null
        return RestBubbleState(
            kind = session.kind,
            remainingSeconds = if (session.finished) 0 else remaining ?: session.totalSeconds,
            finished = session.finished,
        )
    }

    fun formatClock(seconds: Int): String = "%02d:%02d".format(seconds.coerceAtLeast(0) / 60, seconds.coerceAtLeast(0) % 60)
}
