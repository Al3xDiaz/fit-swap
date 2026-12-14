package com.example.fitswap.timer

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenAppIntentTest {
    @Test
    fun `las notificaciones reanudan la actividad existente sin crear otra`() {
        assertTrue(OPEN_APP_FLAGS and Intent.FLAG_ACTIVITY_SINGLE_TOP != 0)
        assertTrue(OPEN_APP_FLAGS and Intent.FLAG_ACTIVITY_CLEAR_TOP != 0)
        assertEquals(0, OPEN_APP_FLAGS and Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
