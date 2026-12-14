package com.example.fitswap.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseCarouselTest {

    private val ids = listOf("a", "b", "c")

    @Test
    fun `siguiente y anterior avanzan por la lista`() {
        assertEquals("c", ExerciseCarousel.next(ids, "b"))
        assertEquals("a", ExerciseCarousel.previous(ids, "b"))
    }

    @Test
    fun `es circular en los extremos`() {
        assertEquals("a", ExerciseCarousel.next(ids, "c"))
        assertEquals("c", ExerciseCarousel.previous(ids, "a"))
    }

    @Test
    fun `con un solo ejercicio apunta a si mismo`() {
        assertEquals("a", ExerciseCarousel.next(listOf("a"), "a"))
        assertEquals("a", ExerciseCarousel.previous(listOf("a"), "a"))
    }

    @Test
    fun `lista vacia o id ausente devuelve null`() {
        assertNull(ExerciseCarousel.next(emptyList(), "a"))
        assertNull(ExerciseCarousel.previous(ids, "z"))
        assertNull(ExerciseCarousel.position(emptyList(), "a"))
    }

    @Test
    fun `posicion es 1-based con el total`() {
        assertEquals(1 to 3, ExerciseCarousel.position(ids, "a"))
        assertEquals(3 to 3, ExerciseCarousel.position(ids, "c"))
    }
}
