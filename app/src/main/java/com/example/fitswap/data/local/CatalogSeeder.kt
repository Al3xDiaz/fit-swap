package com.example.fitswap.data.local

import androidx.room.withTransaction
import com.example.fitswap.data.catalog.CatalogSource
import com.example.fitswap.data.local.entity.CatalogMetaEntity
import com.example.fitswap.data.local.entity.ExerciseAlternativeEntity
import com.example.fitswap.data.local.entity.META_CATALOG_VERSION
import com.example.fitswap.data.local.entity.SOURCE_CATALOG
import com.example.fitswap.data.local.entity.toEntities
import com.example.fitswap.data.local.entity.toEntity
import kotlinx.coroutines.flow.first

/**
 * Siembra el catálogo (ejercicios, alternativas y la rutina PPL x2) desde los assets, con versión:
 *
 * - Mismo número de versión que el ya instalado → no hace nada (solo lee un archivo de 18 bytes y
 *   una fila de `catalog_meta`).
 * - Primera instalación → ejercicios, alternativas y la rutina (por defecto si no había otra).
 * - Versión nueva → actualiza ejercicios y alternativas del catálogo **sin** pisar los que el
 *   usuario editó y **sin** tocar las rutinas (que el usuario pudo cambiar).
 *
 * Todo en una transacción: un fallo a mitad no deja el catálogo a medias. A diferencia del seed de
 * demostración ([DatabaseSeeder], que ahora solo usan los tests), no siembra historial ni medidas.
 * En una instalación existente solo se reescriben los ejercicios (con `@Upsert`, que también rellena
 * `mechanics` y trae los de movilidad); las rutinas llegan únicamente con "Restablecer rutina PPL×2".
 */
class CatalogSeeder(private val database: FitSwapDatabase, private val source: CatalogSource) {

    suspend fun seedIfNeeded() {
        val meta = database.catalogMetaDao()
        val installed = meta.get(META_CATALOG_VERSION)?.toIntOrNull()
        val target = source.version()
        if (installed == target) return

        val data = source.load()
        database.withTransaction {
            val exerciseDao = database.exerciseDao()
            val userEdited = exerciseDao.userEditedIds().toSet()
            exerciseDao.insertAll(
                data.exercises.filter { it.id !in userEdited }.map { it.toEntity(source = SOURCE_CATALOG) },
            )

            val substituteDao = database.substituteDao()
            substituteDao.deleteAlternativesFor(data.exercises.map { it.id })
            substituteDao.insertAlternatives(data.alternatives.map { (a, b) -> ExerciseAlternativeEntity(a, b) })

            if (installed == null) seedRoutine(data)
            meta.put(CatalogMetaEntity(META_CATALOG_VERSION, target.toString()))
        }
    }

    private suspend fun seedRoutine(data: com.example.fitswap.data.catalog.CatalogData) {
        val routineDao = database.routineDao()
        val existing = routineDao.observeRoutines().first()
        if (existing.any { it.id == data.routine.id }) return
        val routine = data.routine.copy(isDefault = existing.none { it.isDefault })
        val (routineEntity, days, routineExercises) = routine.toEntities()
        routineDao.insertRoutines(listOf(routineEntity))
        routineDao.insertDays(days)
        routineDao.insertRoutineExercises(routineExercises)
    }
}
