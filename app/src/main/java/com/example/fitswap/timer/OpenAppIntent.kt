package com.example.fitswap.timer

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.fitswap.MainActivity

/** Banderas del intent que abren la app desde una notificación: reutiliza la actividad existente
 * (con `launchMode="singleTop"` llega a `onNewIntent`, sin crear otra instancia ni duplicar la
 * pantalla) o, si el proceso murió, la crea en la tarea de la app. */
internal const val OPEN_APP_FLAGS = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP

/** `PendingIntent` para `setContentIntent`: al tocar la notificación reanuda la app donde estaba. */
internal fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent = PendingIntent.getActivity(
    context,
    requestCode,
    Intent(context, MainActivity::class.java)
        .setAction(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .addFlags(OPEN_APP_FLAGS),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)
