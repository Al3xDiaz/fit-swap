package com.example.fitswap.data.repository.room

import com.example.fitswap.data.local.dao.SubstituteDao
import com.example.fitswap.data.local.entity.toDomain
import com.example.fitswap.data.repository.SubstituteRepository
import com.example.fitswap.domain.model.Exercise
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomSubstituteRepository @Inject constructor(private val substituteDao: SubstituteDao) : SubstituteRepository {

    /**
     * Alternativas del catálogo (aristas simétricas de `exercise_alternatives`, en orden por nombre)
     * primero, y después los sustitutos por grupo heredados (`substitute_links`), sin repetir.
     */
    override suspend fun substitutesFor(exerciseId: String): List<Exercise> {
        val alternatives = substituteDao.alternativesFor(exerciseId).map { it.toDomain() }
        val groupIds = substituteDao.groupsFor(exerciseId)
        val grouped = if (groupIds.isEmpty()) emptyList()
        else substituteDao.exercisesInGroups(groupIds, excludingExerciseId = exerciseId).map { it.toDomain() }
        return (alternatives + grouped).distinctBy { it.id }
    }
}
