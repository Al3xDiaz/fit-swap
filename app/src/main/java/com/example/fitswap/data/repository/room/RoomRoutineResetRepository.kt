package com.example.fitswap.data.repository.room

import androidx.room.withTransaction
import com.example.fitswap.data.catalog.CatalogSource
import com.example.fitswap.data.local.FitSwapDatabase
import com.example.fitswap.data.local.entity.SOURCE_CATALOG
import com.example.fitswap.data.local.entity.toEntities
import com.example.fitswap.data.local.entity.toEntity
import com.example.fitswap.data.repository.RoutineResetRepository
import com.example.fitswap.data.repository.RoutineResetResult
import com.example.fitswap.domain.logic.RoutineSync
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Seguridad de datos: `logged_sets.routineExerciseId -> routine_exercises.id` es CASCADE, y
 * `routine_days`/`routine_exercises` cuelgan de `routines` también con CASCADE. Por eso NO se usa
 * `replaceAll`/`clearRoutines`/`REPLACE`: se hace upsert en el lugar (los ids de rutina del
 * catálogo son estables: `ppl-x2-<día>-<slug>`) y solo se borran los slots/días que ya no están en
 * el catálogo (p. ej. la sentadilla Smith del sábado). Las series del día (`logged_sets`) de esos
 * slots obsoletos se pierden por cascada; el historial por ejercicio (`history_points`), cardio,
 * notas, progresión y mediciones cuelgan de `exercises` y no se tocan.
 */
@Singleton
class RoomRoutineResetRepository @Inject constructor(
    private val database: FitSwapDatabase,
    private val source: CatalogSource,
) : RoutineResetRepository {

    override suspend fun resetCatalogRoutine(): RoutineResetResult {
        val data = source.load()
        return database.withTransaction {
            val routineDao = database.routineDao()
            val exerciseDao = database.exerciseDao()

            // Los ejercicios de la rutina deben existir (FK); no se pisa ninguno ya presente.
            val present = exerciseDao.allIds().toSet()
            exerciseDao.insertAll(data.exercises.filter { it.id !in present }.map { it.toEntity(source = SOURCE_CATALOG) })

            val previous = routineDao.getRoutine(data.routine.id)
            val isDefault = previous?.isDefault
                ?: routineDao.defaultCount().let { it == 0 }
            val (routine, days, routineExercises) = data.routine.copy(isDefault = isDefault).toEntities()

            val plan = RoutineSync.plan(
                existingDayIds = routineDao.dayIdsForRoutine(routine.id),
                existingRoutineExerciseIds = routineDao.routineExerciseIdsForRoutine(routine.id),
                targetDayIds = days.map { it.id },
                targetRoutineExerciseIds = routineExercises.map { it.id },
            )

            routineDao.upsertRoutine(routine)
            routineDao.upsertDays(days)
            routineDao.upsertRoutineExercises(routineExercises)
            if (plan.staleRoutineExerciseIds.isNotEmpty()) {
                routineDao.deleteRoutineExercisesByIds(plan.staleRoutineExerciseIds.toList())
            }
            if (plan.staleDayIds.isNotEmpty()) routineDao.deleteDaysByIds(plan.staleDayIds.toList())
            RoutineResetResult(plan.staleRoutineExerciseIds.size, plan.staleDayIds.size)
        }
    }
}
