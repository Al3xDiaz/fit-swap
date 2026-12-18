package com.example.fitswap.domain.logic

import org.junit.Test
import org.junit.Assert.assertEquals

class CardioNotificationStyleTest {
    @Test fun `sdk menor a 36 siempre compat`() {
        for (flag in listOf(true, false)) for (debug in listOf(true, false)) {
            assertEquals(CardioNotificationStyle.COMPAT, CardioNotificationStyle.choose(35, flag, debug))
        }
    }

    @Test fun `sdk 36 con flag apagado es live update`() {
        assertEquals(CardioNotificationStyle.LIVE_UPDATE, CardioNotificationStyle.choose(36, false, true))
        assertEquals(CardioNotificationStyle.LIVE_UPDATE, CardioNotificationStyle.choose(36, false, false))
    }

    @Test fun `flag encendido en debug es colorizado`() {
        assertEquals(CardioNotificationStyle.COLORIZED, CardioNotificationStyle.choose(36, true, true))
        assertEquals(CardioNotificationStyle.COLORIZED, CardioNotificationStyle.choose(37, true, true))
    }

    @Test fun `flag encendido en release se ignora`() {
        assertEquals(CardioNotificationStyle.LIVE_UPDATE, CardioNotificationStyle.choose(36, true, false))
    }
}
