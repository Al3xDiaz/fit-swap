package com.example.fitswap.data.repository

import com.example.fitswap.domain.model.ProgressionDecision
import java.time.LocalDate

/** Decisión de progresión de carga por ejercicio: solo se conserva la más reciente. */
interface ProgressionRepository {
    suspend fun lastDecision(exerciseId: String): ProgressionDecision?
    suspend fun saveDecision(exerciseId: String, decision: ProgressionDecision, date: LocalDate)
}
