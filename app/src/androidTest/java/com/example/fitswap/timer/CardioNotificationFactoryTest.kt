package com.example.fitswap.timer

import android.app.Notification
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.fitswap.domain.logic.CardioNotificationContent
import com.example.fitswap.domain.logic.CardioPhasePlanner
import com.example.fitswap.domain.model.CardioPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Prueba de la notificación del cardio en el dispositivo. */
@RunWith(AndroidJUnit4::class)
class CardioNotificationFactoryTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val schedule = CardioPhasePlanner.buildSchedule(
        listOf(CardioPhase("warmup", 5, 0), CardioPhase("high", 4, 0)),
    )

    @Test
    fun compatEsPublicaOngoingConProgresoYAcciones() {
        val factory = CardioNotificationFactory(context)
        val n = factory.build(CardioNotificationContent.of(true, 60, schedule))
        assertEquals(Notification.VISIBILITY_PUBLIC, n.visibility)
        assertEquals(Notification.CATEGORY_STOPWATCH, n.category)
        assertTrue(n.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertTrue(n.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0)
        assertEquals(300, n.extras.getInt(Notification.EXTRA_PROGRESS_MAX))
        assertEquals(60, n.extras.getInt(Notification.EXTRA_PROGRESS))
        assertEquals(listOf("Pausar", "Detener"), n.actions.map { it.title.toString() })
        assertEquals("Calentamiento · 1/2", n.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("04:00", n.extras.getString(Notification.EXTRA_TEXT))
        assertNotNull(n.contentIntent)
    }

    @Test
    fun enGraciaSoloOfreceCancelar() {
        val n = CardioNotificationFactory(context).build(CardioNotificationContent.grace(4))
        assertEquals(listOf("Cancelar"), n.actions.map { it.title.toString() })
        assertEquals("Empieza en 4 s", n.extras.getString(Notification.EXTRA_TEXT))
    }

    @Test
    fun tarjetaColoreadaEnTodasLasVersionesConVersionPublica() {
        val n = CardioNotificationFactory(context).build(CardioNotificationContent.of(true, 60, schedule))
        assertEquals(CardioNotificationContent.accentOf("warmup"), n.color)
        assertTrue(n.extras.getBoolean("android.colorized"))
        assertNotNull(n.publicVersion)
        assertEquals("Calentamiento · 1/2", n.publicVersion.extras.getString(Notification.EXTRA_TITLE))
    }

    @Test
    fun cardioLibreUsaCronometro() {
        val n = CardioNotificationFactory(context).build(CardioNotificationContent.of(true, 90, emptyList()))
        assertTrue(n.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
    }

    @Test
    fun compatColoreaLaEtapaYEnPausaEsNeutra() {
        val factory = CardioNotificationFactory(context)
        val running = factory.build(CardioNotificationContent.of(true, 400, schedule))
        assertEquals(CardioNotificationContent.accentOf("high"), running.color)
        assertTrue(running.extras.getString(Notification.EXTRA_TEMPLATE)!!.endsWith("DecoratedCustomViewStyle"))
        assertNotNull(running.contentView)
        val paused = factory.build(CardioNotificationContent.of(false, 400, schedule))
        assertEquals("En pausa · 02:20", paused.extras.getString(Notification.EXTRA_TEXT))
        assertEquals(listOf("Reanudar", "Detener"), paused.actions.map { it.title.toString() })
    }
}
