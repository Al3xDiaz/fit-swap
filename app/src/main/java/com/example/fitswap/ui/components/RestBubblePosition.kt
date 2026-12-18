package com.example.fitswap.ui.components

/** Lógica pura de la posición del globo de descanso: distancias (px) al borde derecho e inferior. */
object RestBubblePosition {
    /** Limita [end]/[bottom] para que el globo (de [w] x [h]) quede dentro del área [maxW] x [maxH]. */
    fun clamp(end: Float, bottom: Float, maxW: Float, maxH: Float, w: Float, h: Float): Pair<Float, Float> =
        end.coerceIn(0f, (maxW - w).coerceAtLeast(0f)) to bottom.coerceIn(0f, (maxH - h).coerceAtLeast(0f))

    /** Aplica un delta de arrastre (dx, dy en pantalla) sobre la posición actual y la limita. */
    fun drag(end: Float, bottom: Float, dx: Float, dy: Float, maxW: Float, maxH: Float, w: Float, h: Float): Pair<Float, Float> {
        val (e, b) = clamp(end, bottom, maxW, maxH, w, h)
        return clamp(e - dx, b - dy, maxW, maxH, w, h)
    }
}
