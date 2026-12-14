package com.example.fitswap.domain.model

import kotlinx.serialization.Serializable

/** Mecánica de un ejercicio según el catálogo (`mechanics` en `exercises.json`). */
@Serializable
enum class ExerciseMechanics {
    COMPOUND,
    ISOLATION;

    /** Valor tal como se guarda en la columna `exercises.mechanics` y en el JSON del catálogo. */
    val code: String get() = name.lowercase()

    companion object {
        /** `compound`/`isolation` (sin importar mayúsculas); cualquier otra cosa o nulo → nulo. */
        fun fromCode(code: String?): ExerciseMechanics? =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) }
    }
}
