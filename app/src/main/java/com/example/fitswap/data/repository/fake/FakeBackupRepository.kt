package com.example.fitswap.data.repository.fake

import com.example.fitswap.data.repository.BackupRepository
import com.example.fitswap.domain.logic.BackupFormatException
import com.example.fitswap.domain.model.BodyMeasurementEntry
import com.example.fitswap.domain.model.BodyProfile
import com.example.fitswap.domain.model.CURRENT_BACKUP_FORMAT_VERSION
import com.example.fitswap.domain.model.CardioSession
import com.example.fitswap.domain.model.ExportedAlternative
import com.example.fitswap.domain.model.ExportedData
import com.example.fitswap.domain.model.ExportedExercise
import com.example.fitswap.domain.model.ExportedProgression
import com.example.fitswap.domain.model.GalleryItem
import kotlinx.coroutines.flow.first

/**
 * En memoria, para tests JVM: reutiliza los fakes de rutinas/historial/notas/ajustes y guarda en
 * listas propias el resto de los tipos de dato. Imita la semántica transaccional de
 * `RoomBackupRepository`: valida referencias antes de escribir, no toca las secciones v2 al
 * importar una v1 y, si algo falla a mitad ([failAtStep] simula un fallo), restaura el estado previo.
 */
class FakeBackupRepository(
    val routines: FakeRoutineRepository = FakeRoutineRepository(),
    val history: FakeHistoryRepository = FakeHistoryRepository(),
    val notes: FakeNotesRepository = FakeNotesRepository(),
    val settings: FakeSettingsRepository = FakeSettingsRepository(),
    /** Ids de ejercicio válidos; `null` desactiva la validación de referencias. */
    private val knownExerciseIds: Set<String>? = null,
) : BackupRepository {

    var exercises: List<ExportedExercise> = emptyList()
    var exerciseAlternatives: List<ExportedAlternative> = emptyList()
    var progression: List<ExportedProgression> = emptyList()
    var cardioSessions: List<CardioSession> = emptyList()
    var bodyMeasurements: List<BodyMeasurementEntry> = emptyList()
    var bodyProfile: BodyProfile = BodyProfile()
    var galleryItems: List<GalleryItem> = emptyList()

    /** Si no es nulo, la importación lanza una excepción al llegar a ese paso (1 = rutinas, …). */
    var failAtStep: Int? = null
    var importCount = 0
        private set

    override suspend fun exportData(): ExportedData = ExportedData(
        formatVersion = CURRENT_BACKUP_FORMAT_VERSION,
        routines = routines.observeRoutines().first(),
        history = history.observeAllHistory().first(),
        notes = notes.observeAllNotes().first(),
        settings = settings.observeSettings().first(),
        exercises = exercises,
        exerciseAlternatives = exerciseAlternatives,
        progression = progression,
        cardioSessions = cardioSessions,
        bodyMeasurements = bodyMeasurements,
        bodyProfile = bodyProfile,
        galleryItems = galleryItems,
    )

    override suspend fun importData(data: ExportedData) {
        importCount++
        known(data)?.let { known ->
            val missing = (data.history.map { it.exerciseId } + data.notes.map { it.exerciseId })
                .filter { it !in known }.distinct()
            if (missing.isNotEmpty()) {
                throw BackupFormatException("hace referencia a ejercicios que no existen (${missing.joinToString()})")
            }
        }
        val snapshot = exportData()
        try {
            var step = 0
            fun step() {
                step++
                if (failAtStep == step) throw IllegalStateException("fallo simulado en el paso $step")
            }
            routines.replaceRoutines(data.routines); step()
            history.replaceAllHistory(data.history); step()
            notes.replaceAllNotes(data.notes); step()
            if (data.formatVersion >= 2) {
                exercises = data.exercises; exerciseAlternatives = data.exerciseAlternatives; step()
                cardioSessions = data.cardioSessions; step()
                galleryItems = data.galleryItems; step()
                progression = data.progression; step()
                bodyMeasurements = data.bodyMeasurements; step()
                bodyProfile = data.bodyProfile; step()
            }
            settings.replaceSettings(data.settings); step()
        } catch (e: Exception) {
            restore(snapshot)
            throw e
        }
    }

    private fun known(data: ExportedData): Set<String>? =
        knownExerciseIds?.let { it + data.exercises.map { e -> e.exercise.id } }

    private suspend fun restore(s: ExportedData) {
        routines.replaceRoutines(s.routines)
        history.replaceAllHistory(s.history)
        notes.replaceAllNotes(s.notes)
        settings.replaceSettings(s.settings)
        exercises = s.exercises
        exerciseAlternatives = s.exerciseAlternatives
        progression = s.progression
        cardioSessions = s.cardioSessions
        bodyMeasurements = s.bodyMeasurements
        bodyProfile = s.bodyProfile
        galleryItems = s.galleryItems
    }
}
