package com.example.fitswap.timer

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RestSessionsTest {
    private fun between() = RestSessions.started(RestKind.BETWEEN_EXERCISES, "a", 180, 180)
    private fun set() = RestSessions.started(RestKind.SET, "a", 60, 60)

    @Test fun `el descanso entre ejercicios sobrevive al cambio de ejercicio`() {
        val s = between()
        assertEquals(s, RestSessions.onExerciseEntered(s, "b"))
    }

    @Test fun `el descanso de serie se cancela al entrar a otro ejercicio pero no al mismo`() {
        val s = set()
        assertNull(RestSessions.onExerciseEntered(s, "b"))
        assertEquals(s, RestSessions.onExerciseEntered(s, "a"))
    }

    @Test fun `cancelSetRest solo limpia el de serie`() {
        assertNull(RestSessions.cancelSetRest(set()))
        assertNotNull(RestSessions.cancelSetRest(between()))
    }

    @Test fun `llegar a cero marca terminado y el globo muestra 0`() {
        var s = RestSessions.onRemaining(set(), 1)
        s = RestSessions.onRemaining(s, 0)
        s = RestSessions.onRemaining(s, null)
        assertTrue(s!!.finished)
        val bubble = RestSessions.toBubble(s, null)!!
        assertTrue(bubble.finished)
        assertEquals(0, bubble.remainingSeconds)
    }

    @Test fun `cancelar desde la notificacion en pleno conteo limpia la sesion`() {
        val s = RestSessions.onRemaining(set(), 40)
        assertNull(RestSessions.onRemaining(s, null))
    }

    @Test fun `antes de que el servicio publique nada la sesion espera`() {
        val s = RestSessions.started(RestKind.SET, "a", 60, null)
        assertEquals(s, RestSessions.onRemaining(s, null))
        assertEquals(60, RestSessions.toBubble(s, null)!!.remainingSeconds)
    }

    @Test fun `al terminar el aviso el de serie desaparece y el de entre ejercicios solo oculta el globo`() {
        val done = { s: RestSession -> RestSessions.onRemaining(RestSessions.onRemaining(s, 0), null)!! }
        assertNull(RestSessions.hideFinishedBubble(done(set())))
        val hidden = RestSessions.hideFinishedBubble(done(between()))!!
        assertTrue(hidden.finished)
        assertNull(RestSessions.toBubble(hidden, null))
        // Si no terminó no se oculta nada.
        assertEquals(between(), RestSessions.hideFinishedBubble(between()))
    }

    @Test fun `formato mm ss`() {
        assertEquals("00:00", RestSessions.formatClock(0))
        assertEquals("03:05", RestSessions.formatClock(185))
        assertEquals("00:00", RestSessions.formatClock(-4))
    }

    // ---- RestSessionHolder con FakeRestTimer ----

    private fun holder(timer: FakeRestTimer) = RestSessionHolder(timer, CoroutineScope(Dispatchers.Unconfined))

    @Test fun `mas 30 s suma al restante conservando tipo y dueno`() {
        val timer = FakeRestTimer()
        val h = holder(timer)
        h.start(RestKind.BETWEEN_EXERCISES, "a", 180)
        h.extend(30)
        assertEquals(210, timer.remainingSeconds.value)
        assertTrue(timer.lastStartedBetweenExercises)
        assertEquals("a", h.session.value!!.ownerExerciseId)
    }

    @Test fun `mas 30 s tras terminar reinicia con 30`() {
        val timer = FakeRestTimer()
        val h = holder(timer)
        h.start(RestKind.SET, "a", 60)
        timer.complete()
        assertTrue(h.session.value!!.finished)
        h.extend(30)
        assertEquals(30, timer.remainingSeconds.value)
        assertFalse(h.session.value!!.finished)
    }

    @Test fun `cerrar cancela el timer y limpia la sesion`() {
        val timer = FakeRestTimer()
        val h = holder(timer)
        h.start(RestKind.BETWEEN_EXERCISES, "a", 180)
        h.close()
        assertNull(h.session.value)
        assertNull(timer.remainingSeconds.value)
    }

    @Test fun `el holder cancela el descanso de serie al entrar a otro ejercicio y conserva el de entre ejercicios`() {
        val timer = FakeRestTimer()
        val h = holder(timer)
        h.start(RestKind.SET, "a", 60)
        h.onExerciseEntered("b")
        assertNull(h.session.value)
        assertNull(timer.remainingSeconds.value)

        h.start(RestKind.BETWEEN_EXERCISES, "a", 180)
        h.onExerciseEntered("b")
        assertEquals(180, timer.remainingSeconds.value)
        assertNotNull(h.session.value)
    }
}
