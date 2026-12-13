package com.example.fitswap.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.fitswap.data.catalog.CatalogData
import com.example.fitswap.data.catalog.CatalogSource
import com.example.fitswap.data.catalog.AssetCatalogSource
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.ExerciseMechanics
import com.example.fitswap.domain.model.Routine
import com.example.fitswap.domain.model.ExerciseType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Cubre el seed de producción ([CatalogSeeder]) con un catálogo chico en memoria. */
@RunWith(AndroidJUnit4::class)
class CatalogSeederTest {

    private lateinit var database: FitSwapDatabase

    private class FakeSource(var version: Int, var data: CatalogData) : CatalogSource {
        override fun version() = version
        override fun load() = data
    }

    private fun ex(id: String, name: String) = Exercise(id, name, "Pecho", "Barra", slug = id, notes = "n-$id")
    private fun catalog(version: Int, names: Map<String, String>) = CatalogData(
        version = version,
        exercises = names.map { (id, name) -> ex(id, name) },
        alternatives = listOf("a" to "b", "b" to "a"),
        routine = Routine(id = "r", name = "R", days = emptyList(), isDefault = true),
    )

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, FitSwapDatabase::class.java).build()
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun primeraInstalacionSiembraEjerciciosAlternativasYRutina() = runBlocking {
        CatalogSeeder(database, FakeSource(1, catalog(1, mapOf("a" to "A", "b" to "B")))).seedIfNeeded()

        assertEquals(setOf("a", "b"), database.exerciseDao().allIds().toSet())
        assertEquals(listOf("b"), database.substituteDao().alternativesFor("a").map { it.id })
    }

    @Test
    fun mismaVersionNoVuelveASembrar() = runBlocking {
        val source = FakeSource(1, catalog(1, mapOf("a" to "A", "b" to "B")))
        CatalogSeeder(database, source).seedIfNeeded()
        source.data = catalog(1, mapOf("a" to "CAMBIADO", "b" to "B"))
        CatalogSeeder(database, source).seedIfNeeded()

        assertEquals("A", database.exerciseDao().getExercise("a")!!.name)
    }

    @Test
    fun versionNuevaActualizaPeroRespetaLosEjerciciosEditadosPorElUsuario() = runBlocking {
        val source = FakeSource(1, catalog(1, mapOf("a" to "A", "b" to "B")))
        CatalogSeeder(database, source).seedIfNeeded()
        val edited = database.exerciseDao().getExercise("a")!!.copy(name = "Mi A", userEdited = true)
        database.exerciseDao().update(edited)

        source.version = 2
        source.data = catalog(2, mapOf("a" to "A v2", "b" to "B v2"))
        CatalogSeeder(database, source).seedIfNeeded()

        assertEquals("Mi A", database.exerciseDao().getExercise("a")!!.name)
        assertEquals("B v2", database.exerciseDao().getExercise("b")!!.name)
        assertTrue(database.exerciseDao().getExercise("a")!!.type == ExerciseType.STRENGTH)
    }

    @Test
    fun versionNuevaRellenaMechanicsEnUnaInstalacionExistenteSinPisarLosEditados() = runBlocking {
        val source = FakeSource(1, catalog(1, mapOf("a" to "A", "b" to "B")))
        CatalogSeeder(database, source).seedIfNeeded()
        assertEquals(null, database.exerciseDao().getExercise("a")!!.mechanics)
        database.exerciseDao().update(database.exerciseDao().getExercise("b")!!.copy(userEdited = true))

        source.version = 2
        source.data = CatalogData(
            version = 2,
            exercises = listOf(
                ex("a", "A").copy(mechanics = ExerciseMechanics.COMPOUND),
                ex("b", "B").copy(mechanics = ExerciseMechanics.ISOLATION),
            ),
            alternatives = emptyList(),
            routine = Routine(id = "r", name = "R", days = emptyList(), isDefault = true),
        )
        CatalogSeeder(database, source).seedIfNeeded()

        assertEquals("compound", database.exerciseDao().getExercise("a")!!.mechanics)
        assertEquals(null, database.exerciseDao().getExercise("b")!!.mechanics) // userEdited: no se pisa
    }

    @Test
    fun elCatalogoRealSiembraMovilidadMechanicsYLaRutinaConElBloqueDeMovilidad() = runBlocking {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        CatalogSeeder(database, AssetCatalogSource(assets)).seedIfNeeded()

        val exercises = database.exerciseDao().observeExercises().first()
        assertEquals(72, exercises.size)
        assertEquals(7, exercises.count { it.type == ExerciseType.MOBILITY })
        assertTrue(exercises.filter { it.type == ExerciseType.STRENGTH }.all { it.mechanics != null })
        val monday = database.routineDao().getExercisesForDay("ppl-x2-monday")
        assertEquals(
            listOf("ppl-x2-monday-cardio-start", "ppl-x2-monday-arm-circles", "ppl-x2-monday-thoracic-rotation", "ppl-x2-monday-scapular-retraction"),
            monday.take(4).map { it.id },
        )
        assertEquals("10-15 por sentido (o 30 s)", monday[1].effectiveRepsLabel)
    }
}
