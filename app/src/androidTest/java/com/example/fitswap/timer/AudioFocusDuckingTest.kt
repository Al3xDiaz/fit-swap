package com.example.fitswap.timer

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.example.fitswap.R
import com.example.fitswap.data.repository.fake.FakeSettingsRepository
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Simula una app de música (pide foco GAIN y reproduce en bucle) y dispara el aviso real de FitSwap.
 * Comprueba que el sistema le avise a la música de que debe bajar el volumen (LOSS_TRANSIENT_CAN_DUCK)
 * y que luego recupere el foco (GAIN). No sustituye probar con un reproductor real.
 */
class AudioFocusDuckingTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun el_aviso_baja_el_volumen_de_la_musica_y_lo_restaura() {
        val am = context.getSystemService(AudioManager::class.java)
        val events = CopyOnWriteArrayList<Int>()
        val musicAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val music = MediaPlayer().apply {
            setAudioAttributes(musicAttrs)
            context.resources.openRawResourceFd(R.raw.fitswap_rest_done).use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            isLooping = true
            prepare()
        }
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(musicAttrs)
            .setOnAudioFocusChangeListener { events.add(it) }
            .build()
        try {
            val granted = am.requestAudioFocus(req)
            assertTrue("la 'música' no obtuvo el foco: $granted", granted == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
            music.start()
            Thread.sleep(500)

            val player = DefaultAudioAlertPlayer(AndroidAlertBackend(context), FakeSettingsRepository())
            runBlocking { player.play(AlertKind.REST_DONE) }
            Thread.sleep(4000)

            Log.i("DuckTest", "eventos de foco recibidos por la música: $events; ringer=${am.ringerMode} " +
                "volNotif=${am.getStreamVolume(AudioManager.STREAM_NOTIFICATION)}")
            assertTrue("la música no recibió LOSS_TRANSIENT_CAN_DUCK (-3): $events", events.contains(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK))
            assertTrue("la música no recuperó el foco (GAIN=1): $events", events.lastOrNull() == AudioManager.AUDIOFOCUS_GAIN)
        } finally {
            runCatching { music.release() }
            am.abandonAudioFocusRequest(req)
        }
    }
}
