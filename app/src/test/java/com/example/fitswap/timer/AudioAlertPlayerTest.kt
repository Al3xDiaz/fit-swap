package com.example.fitswap.timer

import com.example.fitswap.data.repository.fake.FakeSettingsRepository
import com.example.fitswap.domain.logic.AlertDeviceState
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeAlertBackend(
    var device: AlertDeviceState = AlertDeviceState(true, false, false, true),
    var focusGranted: Boolean = true,
    var chimeStarts: Boolean = true,
) : AlertBackend {
    val calls = mutableListOf<String>()
    private var onFinished: (() -> Unit)? = null

    override fun deviceState() = device
    override fun requestFocus(): Boolean { calls += "focus"; return focusGranted }
    override fun abandonFocus() { calls += "abandon" }
    override fun startChime(kind: AlertKind, onFinished: () -> Unit): Boolean {
        calls += "chime:$kind"
        this.onFinished = onFinished
        return chimeStarts
    }
    override fun vibrate(kind: AlertKind) { calls += "vibrate:$kind" }
    fun finishChime() = onFinished?.invoke()
}

class AudioAlertPlayerTest {

    private fun player(backend: AlertBackend, settings: FakeSettingsRepository = FakeSettingsRepository()) =
        DefaultAudioAlertPlayer(backend, settings)

    @Test
    fun `pide foco, suena y solo abandona el foco al terminar el sonido`() = runTest {
        val backend = FakeAlertBackend()
        player(backend).play(AlertKind.PHASE_CHANGE)
        assertEquals(listOf("vibrate:PHASE_CHANGE", "focus", "chime:PHASE_CHANGE"), backend.calls)

        backend.finishChime()

        assertEquals("abandon", backend.calls.last())
        assertEquals(1, backend.calls.count { it == "abandon" })
    }

    @Test
    fun `si el chime falla al iniciar abandona el foco de inmediato`() = runTest {
        val backend = FakeAlertBackend(chimeStarts = false)
        player(backend).play(AlertKind.REST_DONE)
        assertEquals(listOf("vibrate:REST_DONE", "focus", "chime:REST_DONE", "abandon"), backend.calls)
    }

    @Test
    fun `si no concede el foco no suena`() = runTest {
        val backend = FakeAlertBackend(focusGranted = false)
        player(backend).play(AlertKind.REST_DONE)
        assertTrue(backend.calls.none { it.startsWith("chime") })
    }

    @Test
    fun `con el interruptor apagado no suena ni vibra ni pide foco`() = runTest {
        val backend = FakeAlertBackend()
        val settings = FakeSettingsRepository().also { it.updateAlertsEnabled(false) }
        player(backend, settings).play(AlertKind.PHASE_CHANGE)
        assertTrue(backend.calls.isEmpty())
    }

    @Test
    fun `en silencio no suena ni vibra pero si baja el volumen de la musica`() = runTest {
        val silent = FakeAlertBackend(device = AlertDeviceState(false, true, false, true))
        player(silent).play(AlertKind.REST_DONE)
        assertEquals(listOf("focus", "abandon"), silent.calls)
    }

    @Test
    fun `con No molestar no suena ni vibra pero si baja el volumen`() = runTest {
        val dnd = FakeAlertBackend(device = AlertDeviceState(true, false, true, true))
        player(dnd).play(AlertKind.PHASE_CHANGE)
        assertEquals(listOf("focus", "abandon"), dnd.calls)
    }

    @Test
    fun `en vibracion vibra y baja el volumen sin sonar`() = runTest {
        val vibrateOnly = FakeAlertBackend(device = AlertDeviceState(false, false, false, true))
        player(vibrateOnly).play(AlertKind.REST_DONE)
        assertEquals(listOf("vibrate:REST_DONE", "focus", "abandon"), vibrateOnly.calls)
    }

    @Test
    fun `el bajon silencioso dura el tiempo configurado antes de soltar el foco`() = runTest {
        val silent = FakeAlertBackend(device = AlertDeviceState(false, true, false, true))
        val job = launch { player(silent).play(AlertKind.REST_DONE) }
        runCurrent()
        assertEquals(listOf("focus"), silent.calls)
        advanceTimeBy(SILENT_DUCK_MILLIS + 1)
        runCurrent()
        job.join()
        assertEquals(listOf("focus", "abandon"), silent.calls)
    }

    @Test
    fun `reactivar el interruptor vuelve a sonar`() = runTest {
        val backend = FakeAlertBackend()
        val settings = FakeSettingsRepository()
        settings.updateAlertsEnabled(false)
        settings.updateAlertsEnabled(true)
        player(backend, settings).play(AlertKind.MILESTONE)
        assertTrue(backend.calls.contains("chime:MILESTONE"))
    }

    @Test
    fun `el pitido de la cuenta atras suena como un aviso normal`() = runTest {
        val backend = FakeAlertBackend()
        player(backend).play(AlertKind.GRACE_TICK)
        assertEquals(listOf("vibrate:GRACE_TICK", "focus", "chime:GRACE_TICK"), backend.calls)
    }

    @Test
    fun `el pitido de la cuenta atras respeta el interruptor de avisos`() = runTest {
        val backend = FakeAlertBackend()
        val settings = FakeSettingsRepository().also { it.updateAlertsEnabled(false) }
        player(backend, settings).play(AlertKind.GRACE_TICK)
        assertTrue(backend.calls.isEmpty())
    }

    @Test
    fun `en silencio la cuenta atras no baja la musica cada segundo`() = runTest {
        val silent = FakeAlertBackend(device = AlertDeviceState(false, true, false, true))
        player(silent).play(AlertKind.GRACE_TICK)
        assertTrue(silent.calls.isEmpty())
    }
}
