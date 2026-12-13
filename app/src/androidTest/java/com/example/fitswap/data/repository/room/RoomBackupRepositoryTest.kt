package com.example.fitswap.data.repository.room

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.fitswap.data.catalog.AssetCatalogSource
import com.example.fitswap.data.local.CatalogSeeder
import com.example.fitswap.data.local.FitSwapDatabase
import com.example.fitswap.data.repository.fake.FakeSettingsRepository
import com.example.fitswap.domain.logic.BackupCodec
import com.example.fitswap.domain.logic.BackupException
import com.example.fitswap.domain.model.AppTheme
import com.example.fitswap.domain.model.BiologicalSex
import com.example.fitswap.domain.model.BodyMeasurementEntry
import com.example.fitswap.domain.model.BodyProfile
import com.example.fitswap.domain.model.CardioSession
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.HistoryPoint
import com.example.fitswap.domain.model.ProgressionDecision
import com.example.fitswap.domain.model.SetType
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Round-trip del respaldo con Room real (en memoria) y el catálogo real de los assets (rutina
 * PPL x2). Es una prueba instrumentada: requiere emulador/dispositivo (`connectedAndroidTest`).
 */
@RunWith(AndroidJUnit4::class)
class RoomBackupRepositoryTest {

    private lateinit var database: FitSwapDatabase
    private lateinit var settings: FakeSettingsRepository
    private lateinit var routines: RoomRoutineRepository
    private lateinit var backup: RoomBackupRepository
    private val day = LocalDate.of(2026, 9, 1)

    @Before
    fun setUp() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, FitSwapDatabase::class.java).build()
        CatalogSeeder(database, AssetCatalogSource(context.assets)).seedIfNeeded()
        settings = FakeSettingsRepository()
        routines = RoomRoutineRepository(database, database.routineDao(), database.exerciseDao())
        backup = RoomBackupRepository(database, routines, settings)
    }

    @After
    fun tearDown() = database.close()

    private suspend fun catalogExerciseId(): String =
        routines.observeRoutines().first().first { it.isDefault }.days.first().exercises.first().exercise.id

    private suspend fun populate() {
        val catalogId = catalogExerciseId()
        val exercises = RoomExerciseRepository(
            database, database.exerciseDao(), database.galleryDao(), database.historyDao(),
            database.noteDao(), database.substituteDao(), database.cardioSessionDao(),
        )
        exercises.addExercise(Exercise("mi-ejercicio", "Mi ejercicio", "Pecho", "Mancuernas"))
        val edited = exercises.getExercise(catalogId)!!
        exercises.updateExercise(edited.copy(name = "Editado por mí"))
        RoomHistoryRepository(database.historyDao())
            .addHistoryPoint(HistoryPoint("h1", "mi-ejercicio", day, SetType.EFFECTIVE, 8, 42.5))
        RoomNotesRepository(database.noteDao()).setNote(catalogId, day, "nota")
        RoomProgressionRepository(database.exerciseProgressionDao())
            .saveDecision("mi-ejercicio", ProgressionDecision.UP, day)
        database.cardioSessionDao().insert(
            com.example.fitswap.data.local.entity.CardioSessionEntity("c1", "mi-ejercicio", day, 900, 3.0, 130, 200),
        )
        RoomBodyMeasurementRepository(database.bodyMeasurementDao())
            .addMeasurement(BodyMeasurementEntry("m1", day, 79.0, waistCm = 82.0))
        RoomBodyProfileRepository(database.bodyProfileDao())
            .updateProfile(BodyProfile(BiologicalSex.FEMALE, 165.0))
        RoomGalleryRepository(database.galleryDao()).addMedia("mi-ejercicio", "content://media/external/images/9", false)
        settings.updateTheme(AppTheme.DARK)
    }

    @Test
    fun roundTripConservaTodosLosDatosYLaRutinaPplQuedaIntacta() = runBlocking {
        populate()
        val pplBefore = routines.observeRoutines().first()
        val catalogCount = database.exerciseDao().count()
        val exported = backup.exportData()
        // Solo viajan los ejercicios del usuario y los editados, no el catálogo completo.
        assertEquals(2, exported.exercises.size)

        val json = BackupCodec.encode(exported)

        // Borra los datos del usuario (el ejercicio propio incluido) y vuelve a importar.
        RoomUserDataResetRepository(database).clearUserData()
        database.exerciseDao().delete("mi-ejercicio")
        settings.updateTheme(AppTheme.LIGHT)
        backup.importData(BackupCodec.decode(json))

        assertEquals(exported, backup.exportData())
        assertEquals(pplBefore, routines.observeRoutines().first())
        assertEquals(catalogCount, database.exerciseDao().count())
        assertEquals(AppTheme.DARK, settings.observeSettings().first().theme)
        assertNotNull(database.exerciseDao().getExercise("mi-ejercicio"))
    }

    @Test
    fun importarSobreLosMismosDatosNoPierdeHijosPorCascada() = runBlocking {
        populate()
        val exported = backup.exportData()

        backup.importData(BackupCodec.decode(BackupCodec.encode(exported)))

        assertEquals(exported, backup.exportData())
    }

    @Test
    fun unaImportacionConReferenciasInvalidasHaceRollbackYNoToca() = runBlocking {
        populate()
        val before = backup.exportData()
        val bad = before.copy(
            history = before.history + HistoryPoint("hx", "no-existe", day, SetType.EFFECTIVE, 5, 10.0),
            notes = emptyList(),
            cardioSessions = listOf(CardioSession("c2", "mi-ejercicio", day, 10, null, null, null)),
        )

        try {
            backup.importData(bad)
            fail("debía fallar")
        } catch (e: BackupException) {
            assertTrue(e.message!!.contains("no se importó nada"))
        }

        assertEquals(before, backup.exportData())
    }

    @Test
    fun unJsonV1NoBorraLasSeccionesNuevas() = runBlocking {
        populate()
        val before = backup.exportData()
        val v1 = """{"routines": [], "history": [], "notes": [], "settings": {}}"""

        backup.importData(BackupCodec.decode(v1))

        val after = backup.exportData()
        assertTrue(after.history.isEmpty())
        assertEquals(before.cardioSessions, after.cardioSessions)
        assertEquals(before.galleryItems, after.galleryItems)
        assertEquals(before.progression, after.progression)
        assertEquals(before.bodyMeasurements, after.bodyMeasurements)
        assertEquals(before.bodyProfile, after.bodyProfile)
        assertEquals(before.exercises, after.exercises)
    }
}
