package com.example.fitswap.data.repository.room

import androidx.room.withTransaction
import com.example.fitswap.data.local.FitSwapDatabase
import com.example.fitswap.data.local.entity.ExerciseAlternativeEntity
import com.example.fitswap.data.local.entity.ExerciseProgressionEntity
import com.example.fitswap.data.local.entity.SOURCE_CATALOG
import com.example.fitswap.data.local.entity.SOURCE_USER
import com.example.fitswap.data.local.entity.embeddedExercises
import com.example.fitswap.data.local.entity.toDomain
import com.example.fitswap.data.local.entity.toEntity
import com.example.fitswap.data.repository.BackupRepository
import com.example.fitswap.data.repository.RoutineRepository
import com.example.fitswap.data.repository.SettingsRepository
import com.example.fitswap.domain.logic.BackupFormatException
import com.example.fitswap.domain.model.CURRENT_BACKUP_FORMAT_VERSION
import com.example.fitswap.domain.model.ExportedAlternative
import com.example.fitswap.domain.model.ExportedData
import com.example.fitswap.domain.model.ExportedExercise
import com.example.fitswap.domain.model.ExportedProgression
import com.example.fitswap.domain.model.ProgressionDecision
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/**
 * Respaldo completo sobre Room. [importData] corre en **una sola transacción** de Room: primero
 * valida (lecturas) y recién después modifica; cualquier excepción deshace todo.
 *
 * - Los ajustes viven en DataStore (fuera de Room), así que se escriben como **último** paso dentro
 *   de la transacción: si falla, Room revierte las tablas; si Room fallara al confirmar, el único
 *   efecto sería haber escrito ajustes válidos (una sola edición atómica de DataStore).
 * - Nada de `REPLACE` sobre tablas padre: los ejercicios se escriben con `@Upsert` (no dispara
 *   `ON DELETE CASCADE`), y las rutinas se reemplazan con [RoutineRepository.replaceRoutines], que
 *   solo inserta ejercicios que faltan (nunca pisa el catálogo).
 * - De `exercises` solo se tocan los ejercicios del usuario y los del catálogo marcados `userEdited`;
 *   el resto del catálogo lo sigue gobernando `CatalogSeeder`.
 * - Archivos v1 (sin `formatVersion`): solo reemplazan rutinas, historial, notas y ajustes; las
 *   demás secciones (cardio, mediciones, galería, progresión, perfil, ejercicios propios) se dejan
 *   como están, porque el archivo no las contiene (no se interpretan como "vacías").
 * - Las `uri` de galería se guardan tal cual; pueden no ser válidas en otro dispositivo.
 */
@Singleton
class RoomBackupRepository @Inject constructor(
    private val database: FitSwapDatabase,
    private val routineRepository: RoutineRepository,
    private val settingsRepository: SettingsRepository,
) : BackupRepository {

    override suspend fun exportData(): ExportedData = database.withTransaction {
        val exercises = database.exerciseDao().userOwnedExercises()
        val exportedIds = exercises.map { it.id }.toSet()
        ExportedData(
            formatVersion = CURRENT_BACKUP_FORMAT_VERSION,
            routines = routineRepository.observeRoutines().first(),
            history = database.historyDao().observeAllHistory().first().map { it.toDomain() },
            notes = database.noteDao().observeAllNotes().first().map { it.toDomain() },
            settings = settingsRepository.observeSettings().first(),
            exercises = exercises.map { ExportedExercise(it.toDomain(), it.source, it.userEdited) },
            exerciseAlternatives = database.substituteDao().allAlternatives()
                .filter { it.exerciseId in exportedIds || it.altExerciseId in exportedIds }
                .map { ExportedAlternative(it.exerciseId, it.altExerciseId) },
            progression = database.exerciseProgressionDao().getAll().mapNotNull { e ->
                ProgressionDecision.entries.firstOrNull { it.name == e.decision }
                    ?.let { ExportedProgression(e.exerciseId, it, e.date) }
            },
            cardioSessions = database.cardioSessionDao().getAll().map { it.toDomain() },
            bodyMeasurements = database.bodyMeasurementDao().getAll().map { it.toDomain() },
            bodyProfile = database.bodyProfileDao().get()?.toDomain() ?: com.example.fitswap.domain.model.BodyProfile(),
            galleryItems = database.galleryDao().getAll().map { it.toDomain() },
        )
    }

    override suspend fun importData(data: ExportedData) {
        database.withTransaction {
            val v2 = data.formatVersion >= 2
            val exerciseDao = database.exerciseDao()

            // 1) Validación previa (solo lecturas): no se borra nada si falta algún ejercicio.
            val ownExercises = if (v2) {
                data.exercises.filter { it.source == SOURCE_USER || it.userEdited }
            } else {
                emptyList()
            }
            val knownIds = exerciseDao.allIds().toSet() +
                ownExercises.map { it.exercise.id } +
                data.routines.flatMap { it.embeddedExercises() }.map { it.id }
            fun checkRefs(label: String, ids: List<String>) {
                val missing = ids.filter { it !in knownIds }.distinct()
                if (missing.isNotEmpty()) {
                    throw BackupFormatException(
                        "$label hace referencia a ejercicios que no existen en este dispositivo " +
                            "(${missing.take(3).joinToString()}${if (missing.size > 3) "…" else ""}); " +
                            "no se importó nada",
                    )
                }
            }
            checkRefs("El historial", data.history.map { it.exerciseId })
            checkRefs("Las notas", data.notes.map { it.exerciseId })
            if (v2) {
                checkRefs("Las sesiones de cardio", data.cardioSessions.map { it.exerciseId })
                checkRefs("La galería", data.galleryItems.map { it.exerciseId })
            }

            // 2) Escritura. Ejercicios propios primero (los demás datos los referencian).
            if (ownExercises.isNotEmpty()) {
                exerciseDao.insertAll(
                    ownExercises.map { it.exercise.toEntity(source = it.source, userEdited = it.userEdited) },
                )
                val substituteDao = database.substituteDao()
                substituteDao.deleteAlternativesFor(ownExercises.map { it.exercise.id })
                val idsNow = exerciseDao.allIds().toSet()
                // Las alternativas hacia ejercicios que no existen en este dispositivo se omiten
                // (son una ayuda de sustitución, no datos del usuario).
                substituteDao.insertAlternatives(
                    data.exerciseAlternatives
                        .filter { it.exerciseId in idsNow && it.altExerciseId in idsNow }
                        .map { ExerciseAlternativeEntity(it.exerciseId, it.altExerciseId) },
                )
            }

            routineRepository.replaceRoutines(data.routines)
            database.historyDao().replaceAll(data.history.map { it.toEntity() })
            database.noteDao().replaceAll(data.notes.map { it.toEntity() })

            if (v2) {
                database.cardioSessionDao().clearAll()
                database.cardioSessionDao().insertAll(data.cardioSessions.map { it.toEntity() })
                database.galleryDao().clearAll()
                database.galleryDao().insertAll(data.galleryItems.map { it.toEntity() })
                database.exerciseProgressionDao().clearAll()
                database.exerciseProgressionDao().putAll(
                    data.progression.map { ExerciseProgressionEntity(it.exerciseId, it.decision.name, it.date) },
                )
                database.bodyMeasurementDao().clearAll()
                database.bodyMeasurementDao().insertAll(data.bodyMeasurements.map { it.toEntity() })
                database.bodyProfileDao().clearAll()
                if (data.bodyProfile.biologicalSex != null || data.bodyProfile.heightCm != null) {
                    database.bodyProfileDao().upsert(data.bodyProfile.toEntity())
                }
            }

            // 3) Ajustes (DataStore): último paso, ver KDoc de la clase.
            settingsRepository.replaceSettings(data.settings)
        }
    }
}
