package com.example.fitswap.domain.model

data class PlannedSet(
    val type: SetType,
    val stageNumber: Int,
    val totalInType: Int,
    val plannedReps: Int,
    val weightFactor: Double,
    val restSeconds: Int,
    /** Tope del rango de repeticiones objetivo (doble progresión), o nulo si es un número fijo. */
    val repsMax: Int? = null,
    val rirMin: Int? = null,
    val rirMax: Int? = null,
    /** Última serie efectiva con regla de RIR especial (0 = al fallo). */
    val isLastSetToFailure: Boolean = false,
)
