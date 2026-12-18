package com.example.fitswap.ui.common

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

/**
 * La app vive bloqueada en vertical (`screenOrientation="portrait"` en el manifiesto); solo la
 * pantalla de cardio puede girar. Cuenta cuántas pantallas de cardio piden rotar a la vez: al
 * navegar de un cardio a otro la nueva entra antes de que la vieja salga de la composición, y sin
 * contador la salida de la vieja volvería a bloquear en vertical mientras el cardio nuevo está visible.
 */
internal object OrientationLock {
    private var rotators = 0

    fun acquire(activity: Activity) {
        rotators++
        apply(activity)
    }

    fun release(activity: Activity) {
        rotators = (rotators - 1).coerceAtLeast(0)
        apply(activity)
    }

    private fun apply(activity: Activity) {
        activity.requestedOrientation = if (rotators > 0) {
            ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }
}

/** Permite girar la pantalla con el sensor mientras [enabled]; al salir (o dejar de estarlo) vuelve a vertical. */
@Composable
fun AllowRotationEffect(enabled: Boolean) {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity, enabled) {
        if (activity == null || !enabled) return@DisposableEffect onDispose {}
        OrientationLock.acquire(activity)
        onDispose { OrientationLock.release(activity) }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
