package com.example.fitswap.ui.screens.tools

import com.example.fitswap.MainDispatcherRule
import com.example.fitswap.data.repository.fake.FakeBackupRepository
import com.example.fitswap.data.repository.fake.FakeRoutineRepository
import com.example.fitswap.data.repository.fake.FakeRoutineResetRepository
import com.example.fitswap.data.repository.RoutineResetResult
import com.example.fitswap.data.repository.fake.FakeUserDataResetRepository
import com.example.fitswap.data.repository.fake.FakeWorkoutSessionRepository
import org.junit.Assert.assertFalse
import com.example.fitswap.domain.model.AppTheme
import com.example.fitswap.domain.model.BiologicalSex
import com.example.fitswap.domain.model.BodyMeasurementEntry
import com.example.fitswap.domain.model.BodyProfile
import com.example.fitswap.domain.model.CardioSession
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.ExportedAlternative
import com.example.fitswap.domain.model.ExportedExercise
import com.example.fitswap.domain.model.ExportedProgression
import com.example.fitswap.domain.model.GalleryItem
import com.example.fitswap.domain.model.HistoryPoint
import com.example.fitswap.domain.model.ProgressionDecision
import com.example.fitswap.domain.model.SetType
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ToolsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val day = LocalDate.of(2026, 9, 1)

    private fun viewModel(
        backupRepository: FakeBackupRepository = FakeBackupRepository(),
        userDataResetRepository: FakeUserDataResetRepository = FakeUserDataResetRepository(),
        workoutSessionRepository: FakeWorkoutSessionRepository = FakeWorkoutSessionRepository(),
        routineResetRepository: FakeRoutineResetRepository = FakeRoutineResetRepository(),
    ) = ToolsViewModel(backupRepository, userDataResetRepository, workoutSessionRepository, routineResetRepository)

    /** Rellena todos los tipos de dato durable del respaldo v2. */
    private suspend fun populate(backup: FakeBackupRepository) {
        backup.settings.updateTheme(AppTheme.DARK)
        backup.notes.setNote("press-de-pecho", day, "nota de prueba")
        backup.history.addHistoryPoint(HistoryPoint("h1", "press-de-pecho", day, SetType.EFFECTIVE, 8, 60.0))
        backup.exercises = listOf(ExportedExercise(Exercise("mio", "Mío", "Pecho", "Barra")))
        backup.exerciseAlternatives = listOf(ExportedAlternative("mio", "press-de-pecho"))
        backup.progression = listOf(ExportedProgression("press-de-pecho", ProgressionDecision.UP, day))
        backup.cardioSessions = listOf(CardioSession("c1", "cinta", day, 600, 2.0, null, 90))
        backup.bodyMeasurements = listOf(BodyMeasurementEntry("m1", day, 81.0, waistCm = 84.0))
        backup.bodyProfile = BodyProfile(BiologicalSex.MALE, 180.0)
        backup.galleryItems = listOf(GalleryItem("g1", "mio", "content://media/1", true))
    }

    @Test
    fun `exportar y volver a importar reproduce todos los tipos de dato`() = runTest {
        val source = FakeBackupRepository()
        populate(source)
        val exportedJson = viewModel(source).buildExportJson()
        val before = source.exportData()
        assertEquals(2, before.formatVersion)

        // Simula una reinstalación: repos vacíos antes de reimportar el backup.
        val fresh = FakeBackupRepository()
        val viewModel = viewModel(fresh)
        viewModel.importFromJson(exportedJson)

        assertEquals(before, fresh.exportData())
        assertEquals(AppTheme.DARK, fresh.settings.observeSettings().first().theme)
        assertEquals("Importación completa", viewModel.uiState.first().message)
    }

    @Test
    fun `importar un json v1 literal funciona y no borra las secciones que el archivo no trae`() = runTest {
        val backup = FakeBackupRepository()
        populate(backup)
        val v1 = """
            {"routines": [], "history": [], "notes": [],
             "settings": {"theme": "LIGHT"}}
        """.trimIndent()
        val viewModel = viewModel(backup)

        viewModel.importFromJson(v1)

        assertEquals("Importación completa", viewModel.uiState.value.message)
        // Lo que el v1 sí trae se reemplaza...
        assertTrue(backup.history.observeAllHistory().first().isEmpty())
        assertEquals(AppTheme.LIGHT, backup.settings.observeSettings().first().theme)
        // ...y lo que no trae se conserva.
        assertEquals(1, backup.cardioSessions.size)
        assertEquals(1, backup.galleryItems.size)
        assertEquals(1, backup.progression.size)
        assertEquals(1, backup.bodyMeasurements.size)
        assertEquals(1, backup.exercises.size)
        assertEquals(180.0, backup.bodyProfile.heightCm!!, 0.0)
    }

    @Test
    fun `una version futura se rechaza sin tocar ningun dato`() = runTest {
        val backup = FakeBackupRepository()
        populate(backup)
        val before = backup.exportData()
        val viewModel = viewModel(backup)

        viewModel.importFromJson("""{"formatVersion": 99, "routines": [], "history": [], "notes": [], "settings": {}}""")

        assertEquals(before, backup.exportData())
        assertEquals(0, backup.importCount)
        val message = viewModel.uiState.value.message!!
        assertTrue(message, message.startsWith("Error al importar"))
        assertTrue(message, message.contains("versión más nueva de la app"))
    }

    @Test
    fun `importar un json invalido expone un error y no toca los datos`() = runTest {
        val backup = FakeBackupRepository()
        populate(backup)
        val before = backup.exportData()
        val viewModel = viewModel(backup)

        viewModel.importFromJson("esto no es json")

        assertEquals(before, backup.exportData())
        assertEquals(0, backup.importCount)
        assertTrue(viewModel.uiState.first().message?.startsWith("Error al importar") == true)
    }

    @Test
    fun `si la importacion falla a mitad se restaura el estado previo completo`() = runTest {
        val source = FakeBackupRepository()
        populate(source)
        val json = viewModel(source).buildExportJson()

        val target = FakeBackupRepository()
        target.notes.setNote("otro", day, "nota previa")
        target.bodyProfile = BodyProfile(BiologicalSex.FEMALE, 160.0)
        val before = target.exportData()
        for (step in 1..10) {
            target.failAtStep = step
            val viewModel = viewModel(target)

            viewModel.importFromJson(json)

            assertEquals("paso $step", before, target.exportData())
            val message = viewModel.uiState.value.message!!
            assertTrue(message, message.startsWith("Error al importar"))
            assertTrue(message, message.contains("No se modificó ningún dato"))
        }
    }

    @Test
    fun `referencias a ejercicios inexistentes se rechazan sin tocar nada`() = runTest {
        val target = FakeBackupRepository(knownExerciseIds = setOf("press-de-pecho"))
        val before = target.exportData()
        val source = FakeBackupRepository()
        source.history.addHistoryPoint(HistoryPoint("h1", "fantasma", day, SetType.EFFECTIVE, 8, 60.0))
        val json = viewModel(source).buildExportJson()
        val viewModel = viewModel(target)

        viewModel.importFromJson(json)

        assertEquals(before, target.exportData())
        assertTrue(viewModel.uiState.value.message!!.startsWith("Error al importar"))
    }

    @Test
    fun `limpiar datos pide confirmacion y no borra hasta confirmar`() = runTest {
        val reset = FakeUserDataResetRepository()
        val viewModel = viewModel(userDataResetRepository = reset)

        viewModel.onClearDataRequested()
        assertTrue(viewModel.uiState.value.showClearDataConfirm)
        assertEquals(0, reset.clearCount)

        viewModel.onClearDataDismissed()
        assertFalse(viewModel.uiState.value.showClearDataConfirm)
        assertEquals(0, reset.clearCount)
    }

    @Test
    fun `confirmar limpiar datos borra datos de usuario, limpia sustituciones y avisa`() = runTest {
        val reset = FakeUserDataResetRepository()
        val session = FakeWorkoutSessionRepository()
        session.substituteExercise("slot", com.example.fitswap.data.repository.fake.ExerciseCatalog.pressDeHombroEnMaquina)
        val viewModel = viewModel(userDataResetRepository = reset, workoutSessionRepository = session)

        viewModel.onClearDataRequested()
        viewModel.onClearDataConfirmed()

        assertEquals(1, reset.clearCount)
        assertFalse(viewModel.uiState.value.showClearDataConfirm)
        assertEquals("Datos de usuario borrados", viewModel.uiState.value.message)
        assertEquals(null, session.observeSubstitution("slot").first())
    }

    @Test
    fun `si el borrado falla se informa el error`() = runTest {
        val viewModel = viewModel(userDataResetRepository = FakeUserDataResetRepository(IllegalStateException("boom")))

        viewModel.onClearDataConfirmed()

        assertEquals("Error al limpiar datos: boom", viewModel.uiState.value.message)
    }

    @Test
    fun `limpiar datos no toca las rutinas del repositorio de rutinas`() = runTest {
        val routineRepository = FakeRoutineRepository()
        val before = routineRepository.observeRoutines().first()
        val viewModel = viewModel(FakeBackupRepository(routines = routineRepository))

        viewModel.onClearDataConfirmed()

        assertEquals(before, routineRepository.observeRoutines().first())
    }

    @Test
    fun `restablecer rutina pide confirmacion y no ejecuta hasta confirmar`() = runTest {
        val routineReset = FakeRoutineResetRepository()
        val viewModel = viewModel(routineResetRepository = routineReset)

        viewModel.onResetRoutineRequested()
        assertTrue(viewModel.uiState.value.showResetRoutineConfirm)
        assertEquals(0, routineReset.resetCount)

        viewModel.onResetRoutineDismissed()
        assertFalse(viewModel.uiState.value.showResetRoutineConfirm)
        assertEquals(0, routineReset.resetCount)
    }

    @Test
    fun `confirmar restablecer rutina la reaplica, avisa y no borra datos de usuario`() = runTest {
        val routineReset = FakeRoutineResetRepository(result = RoutineResetResult(removedSlots = 1, removedDays = 0))
        val userReset = FakeUserDataResetRepository()
        val session = FakeWorkoutSessionRepository()
        session.substituteExercise("slot", com.example.fitswap.data.repository.fake.ExerciseCatalog.pressDeHombroEnMaquina)
        val viewModel = viewModel(
            userDataResetRepository = userReset,
            workoutSessionRepository = session,
            routineResetRepository = routineReset,
        )

        viewModel.onResetRoutineRequested()
        viewModel.onResetRoutineConfirmed()

        assertEquals(1, routineReset.resetCount)
        assertEquals(0, userReset.clearCount)
        assertFalse(viewModel.uiState.value.showResetRoutineConfirm)
        assertEquals("Rutina PPL x2 restablecida (1 ejercicios y 0 días retirados)", viewModel.uiState.value.message)
        assertEquals(null, session.observeSubstitution("slot").first())
    }

    @Test
    fun `si restablecer la rutina falla se informa el error`() = runTest {
        val viewModel = viewModel(routineResetRepository = FakeRoutineResetRepository(IllegalStateException("boom")))

        viewModel.onResetRoutineConfirmed()

        assertEquals("Error al restablecer la rutina: boom", viewModel.uiState.value.message)
    }
}
