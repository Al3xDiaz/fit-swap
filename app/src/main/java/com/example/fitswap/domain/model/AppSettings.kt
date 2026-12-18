package com.example.fitswap.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppTheme { LIGHT, DARK, SYSTEM }

@Serializable
enum class UiDensity { COMPACT, COMFORTABLE }

@Serializable
enum class UnitSystem { METRIC, IMPERIAL }

/** Paletas de color seleccionables además del toggle claro/oscuro (ver `ui/theme/Theme.kt`).
 * `DYNAMIC` mantiene el comportamiento previo (Material You basado en el wallpaper, Android 12+). */
@Serializable
enum class ColorPalette { DYNAMIC, CLASSIC, ENERGY, STEEL, NEON }

/** Gracia por defecto de la cuenta atrás previa al cardio (segundos). */
const val DEFAULT_CARDIO_GRACE_SECONDS = 5

/** Rango de la cuenta atrás del cardio al activarla (Configuraciones); 0 = desactivada. */
const val MIN_CARDIO_GRACE_SECONDS = 1

/** Máximo de la cuenta atrás; el respaldo acepta 0..[MAX_CARDIO_GRACE_SECONDS]. */
const val MAX_CARDIO_GRACE_SECONDS = 15

@Serializable
data class AppSettings(
    val theme: AppTheme = AppTheme.SYSTEM,
    val uiDensity: UiDensity = UiDensity.COMFORTABLE,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    /** Descanso entre series, igual para todo ejercicio (ver `SetPlanner.DEFAULT_REST_SECONDS`). */
    val restTimerSeconds: Int = 90,
    val colorPalette: ColorPalette = ColorPalette.DYNAMIC,
    /** Sonido y vibración de los avisos (fin de descanso, cambio de fase de cardio). */
    val alertsEnabled: Boolean = true,
    /** Cuenta atrás previa al cardio (0 = sin gracia). Los respaldos antiguos sin el campo dan 5. */
    val cardioGraceSeconds: Int = DEFAULT_CARDIO_GRACE_SECONDS,
)
