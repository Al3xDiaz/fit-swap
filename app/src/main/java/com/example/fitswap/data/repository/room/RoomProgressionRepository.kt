package com.example.fitswap.data.repository.room

import com.example.fitswap.data.local.dao.ExerciseProgressionDao
import com.example.fitswap.data.local.entity.ExerciseProgressionEntity
import com.example.fitswap.data.repository.ProgressionRepository
import com.example.fitswap.domain.model.ProgressionDecision
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomProgressionRepository @Inject constructor(private val dao: ExerciseProgressionDao) : ProgressionRepository {
    override suspend fun lastDecision(exerciseId: String): ProgressionDecision? =
        dao.get(exerciseId)?.decision?.let { name -> ProgressionDecision.entries.firstOrNull { it.name == name } }

    override suspend fun saveDecision(exerciseId: String, decision: ProgressionDecision, date: LocalDate) {
        dao.put(ExerciseProgressionEntity(exerciseId, decision.name, date))
    }
}
