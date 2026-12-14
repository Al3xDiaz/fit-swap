package com.example.fitswap.data.repository.fake

import com.example.fitswap.data.repository.ProgressionRepository
import com.example.fitswap.domain.model.ProgressionDecision
import java.time.LocalDate

/** En memoria, para tests JVM del ViewModel. */
class FakeProgressionRepository(initial: Map<String, ProgressionDecision> = emptyMap()) : ProgressionRepository {
    val decisions = initial.toMutableMap()
    override suspend fun lastDecision(exerciseId: String) = decisions[exerciseId]
    override suspend fun saveDecision(exerciseId: String, decision: ProgressionDecision, date: LocalDate) {
        decisions[exerciseId] = decision
    }
}
