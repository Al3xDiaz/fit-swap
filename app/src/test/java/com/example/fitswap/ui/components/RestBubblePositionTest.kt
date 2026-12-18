package com.example.fitswap.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class RestBubblePositionTest {
    private val args = floatArrayOf(1000f, 2000f, 200f, 100f) // maxW, maxH, w, h

    private fun drag(end: Float, bottom: Float, dx: Float, dy: Float) =
        RestBubblePosition.drag(end, bottom, dx, dy, args[0], args[1], args[2], args[3])

    @Test fun `arrastrar a la izquierda y arriba aumenta las distancias al borde derecho e inferior`() {
        assertEquals(150f to 300f, drag(100f, 200f, -50f, -100f))
    }

    @Test fun `los deltas se acumulan sobre la posicion vigente`() {
        var pos = 100f to 200f
        repeat(5) { pos = drag(pos.first, pos.second, -20f, -20f) }
        assertEquals(200f to 300f, pos)
    }

    @Test fun `llega a las cuatro esquinas y no se sale`() {
        assertEquals(800f to 1900f, drag(100f, 100f, -5000f, -5000f)) // arriba-izquierda
        assertEquals(0f to 0f, drag(100f, 100f, 5000f, 5000f)) // abajo-derecha
        assertEquals(800f to 0f, drag(100f, 100f, -5000f, 5000f)) // abajo-izquierda
        assertEquals(0f to 1900f, drag(100f, 100f, 5000f, -5000f)) // arriba-derecha
    }

    @Test fun `si el area es menor que el globo queda en cero`() {
        assertEquals(0f to 0f, RestBubblePosition.clamp(50f, 50f, 100f, 50f, 200f, 100f))
    }

    @Test fun `una posicion guardada fuera de limites se corrige al girar`() {
        assertEquals(300f to 100f, RestBubblePosition.clamp(900f, 400f, 500f, 200f, 200f, 100f))
    }
}
