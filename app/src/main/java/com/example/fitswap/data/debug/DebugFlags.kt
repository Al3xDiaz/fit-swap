package com.example.fitswap.data.debug

import android.content.Context

/**
 * Ajustes SOLO de depuración, persistidos en SharedPreferences propias. No forman parte de
 * `AppSettings`, ni del respaldo, ni de Configuraciones. La UI que los cambia solo existe en debug.
 */
object DebugFlags {
    private const val PREFS = "debug_flags"
    private const val KEY_CARDIO_COLORIZED = "cardioNotificationColorized"

    fun isCardioNotificationColorized(context: Context): Boolean =
        prefs(context).getBoolean(KEY_CARDIO_COLORIZED, false)

    fun setCardioNotificationColorized(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_CARDIO_COLORIZED, value).apply()
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
