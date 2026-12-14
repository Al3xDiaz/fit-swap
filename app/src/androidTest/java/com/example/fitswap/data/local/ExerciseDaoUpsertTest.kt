package com.example.fitswap.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.fitswap.data.local.entity.ExerciseEntity
import com.example.fitswap.data.local.entity.HistoryPointEntity
import com.example.fitswap.data.local.entity.NoteEntity
import com.example.fitswap.domain.model.SetType
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regresión: reinsertar un ejercicio que ya existe no debe borrar sus datos hijos. Con
 * `OnConflictStrategy.REPLACE` SQLite hacía DELETE + INSERT y el `ON DELETE CASCADE` se llevaba el
 * historial y las notas (ocurría, por ejemplo, al importar un respaldo con `replaceRoutines`).
 */
@RunWith(AndroidJUnit4::class)
class ExerciseDaoUpsertTest {

    private lateinit var database: FitSwapDatabase

    private val exercise = ExerciseEntity(
        id = "press-de-pecho", name = "Press de pecho", muscleGroup = "Pecho", equipment = "Máquina", tags = emptyList(),
    )
    private val day = LocalDate.of(2026, 1, 5)

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, FitSwapDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun seedExerciseWithHistoryAndNote() {
        database.exerciseDao().insert(exercise)
        database.historyDao().insert(
            HistoryPointEntity(id = "h1", exerciseId = exercise.id, date = day, type = SetType.EFFECTIVE, reps = 10, weightKg = 80.0),
        )
        database.noteDao().insert(NoteEntity(id = "${exercise.id}|$day", exerciseId = exercise.id, date = day, text = "Subir peso"))
    }

    @Test
    fun insertarDeNuevoUnEjercicioExistenteConservaSuHistorialYNotas() = runBlocking {
        seedExerciseWithHistoryAndNote()

        database.exerciseDao().insert(exercise.copy(name = "Press de pecho (editado)"))

        assertEquals("Press de pecho (editado)", database.exerciseDao().getExercise(exercise.id)?.name)
        assertEquals(1, database.historyDao().observeHistory(exercise.id).first().size)
        assertEquals(1, database.noteDao().observeAllNotes().first().size)
    }

    @Test
    fun insertAllConEjerciosExistentesConservaSuHistorial() = runBlocking {
        seedExerciseWithHistoryAndNote()

        database.exerciseDao().insertAll(listOf(exercise, exercise.copy(id = "otro", name = "Otro")))

        assertEquals(2, database.exerciseDao().count())
        assertEquals(1, database.historyDao().observeHistory(exercise.id).first().size)
    }
}
