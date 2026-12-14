package com.example.fitswap.data.repository.room

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.fitswap.data.catalog.CatalogData
import com.example.fitswap.data.catalog.CatalogSource
import com.example.fitswap.data.local.FitSwapDatabase
import com.example.fitswap.data.local.entity.CardioSessionEntity
import com.example.fitswap.data.local.entity.LoggedSetEntity
import com.example.fitswap.data.local.entity.toEntities
import com.example.fitswap.data.local.entity.toEntity
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.ExerciseType
import com.example.fitswap.domain.model.HistoryPoint
import com.example.fitswap.domain.model.Routine
import com.example.fitswap.domain.model.RoutineDay
import com.example.fitswap.domain.model.RoutineExercise
import com.example.fitswap.domain.model.SetType
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Room real en memoria: reaplicar la rutina del catálogo conserva historial/notas/cardio y las
 * series de los slots que siguen, y solo retira los slots obsoletos (Smith -> búlgara).
 */
@RunWith(AndroidJUnit4::class)
class RoomRoutineResetRepositoryTest {

    private lateinit var database: FitSwapDatabase
    private val date = LocalDate.of(2026, 9, 1)

    private val smith = Exercise("smith", "Sentadilla Smith", "Piernas", "Smith", slug = "smith")
    private val bulgara = Exercise("bulgara", "Búlgara", "Piernas", "Mancuernas", slug = "bulgara")
    private val cardio = Exercise("treadmill-warmup", "Calentamiento", "Cardio", "Cinta", slug = "treadmill-warmup")
    private val press = Exercise("press", "Press", "Pecho", "Barra", slug = "press")

    private fun slot(day: String, ex: Exercise) = RoutineExercise(
        id = "$day-${ex.id}", exercise = ex, approachSets = 0, effectiveSets = 3,
        effectiveRepsLabel = "8–12", restLabel = "90 s",
    )

    private fun routine(vararg exercises: Exercise, name: String = "PPL") = Routine(
        id = "ppl", name = name, isDefault = true,
        days = listOf(RoutineDay("ppl-sat", "Sábado", exercises.map { slot("ppl-sat", it) }, DayOfWeek.SATURDAY)),
    )

    private class Source(var data: CatalogData) : CatalogSource {
        override fun version() = data.version
        override fun load() = data
    }

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, FitSwapDatabase::class.java).build()
    }

    @After
    fun tearDown() = database.close()

    private suspend fun install(routine: Routine, exercises: List<Exercise>) {
        database.exerciseDao().insertAll(exercises.map { it.toEntity() })
        val (r, d, e) = routine.toEntities()
        database.routineDao().insertRoutines(listOf(r))
        database.routineDao().insertDays(d)
        database.routineDao().insertRoutineExercises(e)
    }

    @Test
    fun reaplicarCambiaSmithPorBulgaraSinBorrarHistorialNiSeriesDeLosSlotsVigentes() = runBlocking {
        install(routine(press, smith), listOf(press, smith, cardio))
        database.historyDao().insert(HistoryPoint("h1", "smith", date, SetType.EFFECTIVE, 8, 60.0).toEntity())
        database.cardioSessionDao().insert(CardioSessionEntity("c1", "treadmill-warmup", date, 600, 2.0, null, 90))
        database.setDao().insert(LoggedSetEntity("s-press", "ppl-sat-press", SetType.EFFECTIVE, 8, 50.0, date))
        database.setDao().insert(LoggedSetEntity("s-smith", "ppl-sat-smith", SetType.EFFECTIVE, 8, 60.0, date))

        val target = routine(press, bulgara, name = "PPL x2")
        val source = Source(CatalogData(4, listOf(press, bulgara, smith), emptyList(), target))
        val result = RoomRoutineResetRepository(database, source).resetCatalogRoutine()

        assertEquals(1, result.removedSlots)
        val slots = database.routineDao().getExercisesForDay("ppl-sat").map { it.id }
        assertEquals(listOf("ppl-sat-press", "ppl-sat-bulgara"), slots)
        assertEquals("PPL x2", database.routineDao().getRoutine("ppl")!!.name)
        // Intacto: historial por ejercicio, cardio y series del slot que sigue.
        assertEquals(1, database.historyDao().observeAllHistory().first().size)
        assertEquals(1, database.cardioSessionDao().getAll().size)
        assertEquals(1, database.setDao().observeLoggedSets("ppl-sat-press", date).first().size)
        // Solo las series del slot retirado se van por cascada.
        assertEquals(0, database.setDao().observeLoggedSets("ppl-sat-smith", date).first().size)
    }

    @Test
    fun enInstalacionSinRutinaLaCreaYEsIdempotente() = runBlocking {
        database.exerciseDao().insertAll(listOf(press).map { it.toEntity() })
        val source = Source(CatalogData(4, listOf(press, bulgara), emptyList(), routine(press, bulgara)))
        val repo = RoomRoutineResetRepository(database, source)

        repo.resetCatalogRoutine()
        val second = repo.resetCatalogRoutine()

        assertEquals(0, second.removedSlots)
        assertEquals(2, database.routineDao().getExercisesForDay("ppl-sat").size)
        assertNotNull(database.exerciseDao().getExercise("bulgara"))
        assertNull(database.routineDao().getRoutine("otra"))
    }

    @Test
    fun reaplicarAgregaElBloqueDeMovilidadConSuDosisSinBorrarNada() = runBlocking {
        val mov1 = Exercise("hip", "Círculo de cadera", "Movilidad", "Peso corporal", type = ExerciseType.MOBILITY, slug = "hip")
        val mov2 = Exercise("squat", "Sentadilla sin peso", "Movilidad", "Peso corporal", type = ExerciseType.MOBILITY, slug = "squat")
        // Instalación v4: sin movilidad.
        install(routine(cardio, press), listOf(cardio, press))
        database.setDao().insert(LoggedSetEntity("s-press", "ppl-sat-press", SetType.EFFECTIVE, 8, 50.0, date))

        val withMobility = Routine(
            id = "ppl", name = "PPL", isDefault = true,
            days = listOf(
                RoutineDay(
                    "ppl-sat", "Sábado",
                    listOf(
                        slot("ppl-sat", cardio),
                        slot("ppl-sat", mov1).copy(effectiveSets = 1, effectiveRepsLabel = "6-8 por pierna", restLabel = "—"),
                        slot("ppl-sat", mov2).copy(effectiveSets = 1, effectiveRepsLabel = "8-10", restLabel = "—"),
                        slot("ppl-sat", press),
                    ),
                    DayOfWeek.SATURDAY,
                ),
            ),
        )
        val result = RoomRoutineResetRepository(database, Source(CatalogData(5, listOf(cardio, press, mov1, mov2), emptyList(), withMobility)))
            .resetCatalogRoutine()

        assertEquals(0, result.removedSlots)
        val slots = database.routineDao().getExercisesForDay("ppl-sat")
        assertEquals(listOf("ppl-sat-treadmill-warmup", "ppl-sat-hip", "ppl-sat-squat", "ppl-sat-press"), slots.map { it.id })
        assertEquals("6-8 por pierna", slots[1].effectiveRepsLabel)
        assertEquals(ExerciseType.MOBILITY, database.exerciseDao().getExercise("hip")!!.type)
        assertEquals(1, database.setDao().observeLoggedSets("ppl-sat-press", date).first().size)
    }
}
