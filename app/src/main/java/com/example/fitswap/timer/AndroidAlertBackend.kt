package com.example.fitswap.timer

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.fitswap.R
import com.example.fitswap.domain.logic.AlertDeviceState
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementación real: [MediaPlayer] con los WAV propios de `res/raw` (el sonido de un
 * NotificationChannel no pide foco de audio, por eso los canales de aviso son mudos y el sonido
 * lo pone esta clase) y [AudioManager] para el foco transitorio.
 */
@Singleton
class AndroidAlertBackend @Inject constructor(
    @ApplicationContext private val context: Context,
) : AlertBackend {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val focusListener = AudioManager.OnAudioFocusChangeListener { }
    private var focusRequest: AudioFocusRequest? = null
    private var player: MediaPlayer? = null

    override fun deviceState(): AlertDeviceState {
        val ringer = audioManager.ringerMode
        val filter = notificationManager.currentInterruptionFilter
        return AlertDeviceState(
            ringerNormal = ringer == AudioManager.RINGER_MODE_NORMAL,
            ringerSilent = ringer == AudioManager.RINGER_MODE_SILENT,
            doNotDisturb = filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN,
            notificationVolumeAudible = audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION) > 0,
        )
    }

    @Synchronized
    override fun requestFocus(): Boolean {
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener(focusListener)
                .build()
            focusRequest = request
            audioManager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusListener, AudioManager.STREAM_NOTIFICATION, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
            )
        }
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    @Synchronized
    override fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            focusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusListener)
        }
    }

    @Synchronized
    override fun startChime(kind: AlertKind, onFinished: () -> Unit): Boolean {
        releasePlayer()
        val resId = when (kind) {
            AlertKind.REST_DONE -> R.raw.fitswap_rest_done
            AlertKind.PHASE_CHANGE -> R.raw.fitswap_phase
            AlertKind.MILESTONE -> R.raw.fitswap_milestone
            AlertKind.GRACE_TICK -> R.raw.fitswap_tick
        }
        val mp = MediaPlayer()
        return try {
            mp.setAudioAttributes(attributes)
            context.resources.openRawResourceFd(resId).use { mp.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            mp.setOnCompletionListener { finish(it, onFinished) }
            mp.setOnErrorListener { p, _, _ -> finish(p, onFinished); true }
            mp.prepare()
            player = mp
            mp.start()
            true
        } catch (e: Exception) {
            runCatching { mp.release() }
            if (player === mp) player = null
            false
        }
    }

    @Synchronized
    private fun finish(mp: MediaPlayer, onFinished: () -> Unit) {
        runCatching { mp.release() }
        if (player === mp) player = null
        onFinished()
    }

    private fun releasePlayer() {
        player?.let { runCatching { it.release() } }
        player = null
    }

    override fun vibrate(kind: AlertKind) {
        val pattern = when (kind) {
            AlertKind.REST_DONE -> longArrayOf(0, 200, 100, 200, 100, 400)
            AlertKind.PHASE_CHANGE -> longArrayOf(0, 350, 150, 350)
            AlertKind.MILESTONE -> longArrayOf(0, 150, 100, 150, 100, 150)
            AlertKind.GRACE_TICK -> longArrayOf(0, 30)
        }
        val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (!vibrator.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(
                VibrationEffect.createWaveform(pattern, -1),
                VibrationAttributes.createForUsage(VibrationAttributes.USAGE_NOTIFICATION),
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, -1)
        }
    }
}
