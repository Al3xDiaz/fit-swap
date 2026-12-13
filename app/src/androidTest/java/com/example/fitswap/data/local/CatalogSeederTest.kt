package com.example.fitswap.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.fitswap.data.catalog.CatalogData
import com.example.fitswap.data.catalog.CatalogSource
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.Routine
import com.example.fitswap.domain.model.ExerciseType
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
}
