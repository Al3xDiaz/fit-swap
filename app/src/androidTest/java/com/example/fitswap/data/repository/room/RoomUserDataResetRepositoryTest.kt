package com.example.fitswap.data.repository.room

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.fitswap.data.local.FitSwapDatabase
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.HistoryPoint
import com.example.fitswap.domain.model.ProgressionDecision
import com.example.fitswap.domain.model.SetType
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Verifica con Room real (en memoria) que limpiar datos de usuario conserva ejercicios y rutinas. */
@RunWith(AndroidJUnit4::class)
class RoomUserDataResetRepositoryTest {

    private lateinit var database: FitSwapDatabase

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, FitSwapDatabase::class.java).build()
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun limpiarDatosBorraHistorialNotasYProgresionPeroConservaCatalogoYRutinas() = runBlocking {
        val exerciseRepository = RoomExerciseRepository(
            database, database.exerciseDao(), database.galleryDao(), database.historyDao(),
            database.noteDao(), database.substituteDao(), database.cardioSessionDao(),
        )
        val routineRepository = RoomRoutineRepository(database, database.routineDao(), database.exerciseDao())
        val date = LocalDate.of(2026, 9, 1)
        val exercise = Exercise("press", "Press", "Pecho", "Barra")
        exerciseRepository.addExercise(exercise)
        val routineId = routineRepository.createRoutine("PPL")
        routineRepository.setDefaultRoutine(routineId)
        RoomHistoryRepository(database.historyDao())
            .addHistoryPoint(HistoryPoint("p1", exercise.id, date, SetType.EFFECTIVE, 8, 60.0))
        RoomNotesRepository(database.noteDao()).setNote(exercise.id, date, "nota")
        RoomProgressionRepository(database.exerciseProgressionDao())
            .saveDecision(exercise.id, ProgressionDecision.UP, date)

        RoomUserDataResetRepository(database).clearUserData()

        assertTrue(database.historyDao().observeAllHistory().first().isEmpty())
        assertTrue(database.noteDao().observeAllNotes().first().isEmpty())
        assertNull(RoomProgressionRepository(database.exerciseProgressionDao()).lastDecision(exercise.id))
        assertEquals(listOf(exercise.id), database.exerciseDao().allIds())
        val routines = routineRepository.observeRoutines().first()
        assertEquals(listOf(routineId), routines.map { it.id })
        assertTrue(routines.single().isDefault)
    }
}
