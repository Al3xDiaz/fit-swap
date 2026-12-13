package com.example.fitswap.data.catalog

import com.example.fitswap.domain.model.ExerciseType
import java.io.File
import org.junit.Test

private fun assertTrue(cond: Boolean, message: String = "") = org.junit.Assert.assertTrue(message, cond)
private fun assertFalse(cond: Boolean, message: String = "") = org.junit.Assert.assertFalse(message, cond)
private fun <T> assertEquals(expected: T, actual: T, message: String = "") = org.junit.Assert.assertEquals(message, expected, actual)

/** Contrato de los JSON reales de `assets/catalog/`: si alguien regenera los assets con datos
 * inconsistentes, la suite JVM falla antes de que el seed rompa la app en el teléfono. */
class CatalogContractTest {

    private val dir = File("src/main/assets/catalog")
    private fun read(name: String) = File(dir, name).readText(Charsets.UTF_8)

    private val data: CatalogData by lazy {
        CatalogParser.parse(
            version = CatalogParser.parseVersion(read("catalog-version.json")),
            musclesJson = read("muscles.json"),
            exercisesJson = read("exercises.json"),
            routineJson = read("routine-ppl-x2.json"),
        )
    }

    @Test
    fun `catalog has 62 strength exercises with unique ids plus 2 cardio`() {
        val strength = data.exercises.filter { it.type == ExerciseType.STRENGTH }
        assertEquals(62, strength.size)
        assertEquals(data.exercises.size, data.exercises.map { it.id }.toSet().size)
        assertEquals(2, data.exercises.count { it.type == ExerciseType.CARDIO })
    }

    @Test
    fun `alternatives are reciprocal and never self-referencing`() {
        val pairs = data.alternatives.toSet()
        assertTrue(pairs.isNotEmpty())
        pairs.forEach { (a, b) ->
            assertTrue(a != b)
            assertTrue((b to a) in pairs, "falta la arista inversa de $a -> $b")
        }
    }

    @Test
    fun `routine has 6 days and every day starts and ends with cardio`() {
        val days = data.routine.days
        assertEquals(6, days.size)
        days.forEach { day ->
            assertEquals(ExerciseType.CARDIO, day.exercises.first().exercise.type, day.id)
            assertEquals(ExerciseType.CARDIO, day.exercises.last().exercise.type, day.id)
            assertTrue(day.exercises.first().id.endsWith("cardio-start"))
            assertTrue(day.exercises.last().id.endsWith("cardio-end"))
        }
    }

    @Test
    fun `routine exercises reference catalog exercises and use the structured scheme`() {
        val ids = data.exercises.map { it.id }.toSet()
        data.routine.days.flatMap { it.exercises }.forEach { re ->
            assertTrue(re.exercise.id in ids, re.id)
            if (re.exercise.type == ExerciseType.STRENGTH) {
                assertTrue(re.hasStructuredScheme, re.id)
                assertTrue(re.repsMin!! <= re.repsMax!!, re.id)
                assertEquals(re.warmupStages.size, re.approachSets, re.id)
                assertTrue(re.effectiveSets in 1..8, re.id)
            } else {
                assertTrue(re.cardioPhases.isNotEmpty(), re.id)
            }
        }
        val routineExerciseIds = data.routine.days.flatMap { it.exercises }.map { it.id }
        assertEquals(routineExerciseIds.size, routineExerciseIds.toSet().size)
    }

    @Test
    fun `strength sets per day match the published totals`() {
        val totals = data.routine.days.map { day ->
            day.exercises.filter { it.exercise.type == ExerciseType.STRENGTH }.sumOf { it.effectiveSets }
        }
        assertEquals(listOf(19, 24, 27, 20, 23, 29), totals)
    }

    @Test
    fun `open media only comes from the allowed authors with attribution`() {
        val withMedia = data.exercises.filter { it.media != null }
        assertEquals(18, withMedia.size)
        withMedia.flatMap { it.media!!.images }.forEach { img ->
            assertTrue(img.author in setOf("Everkinetic", "wger.de"), img.url)
            assertTrue(img.url.startsWith("https://"), img.url)
            assertTrue(img.license.startsWith("CC"), img.url)
            assertTrue(img.sourceUrl.startsWith("https://"), img.url)
        }
    }

    @Test
    fun `raw json alternatives are reciprocal without relying on the parser`() {
        val raw = kotlinx.serialization.json.Json.parseToJsonElement(read("exercises.json"))
            .let { it as kotlinx.serialization.json.JsonArray }
            .associate { e ->
                val o = e as kotlinx.serialization.json.JsonObject
                (o.getValue("id") as kotlinx.serialization.json.JsonPrimitive).content.toInt() to
                    (o.getValue("alternatives") as kotlinx.serialization.json.JsonArray)
                        .map { (it as kotlinx.serialization.json.JsonPrimitive).content.toInt() }
            }
        assertTrue(raw.size >= 60, "se esperaban ~62 ejercicios, hay ${raw.size}")
        raw.forEach { (id, alts) ->
            alts.forEach { alt -> assertTrue(id in raw[alt].orEmpty(), "$id lista a $alt pero no al revés") }
        }
    }

    @Test
    fun `assets do not reference third party gif sources`() {
        dir.listFiles()!!.forEach { file ->
            val text = file.readText(Charsets.UTF_8).lowercase()
            listOf("gymvisual", "jefit", "strengthlog", "hasaneyldrm", ".gif").forEach {
                assertTrue(it !in text, "${file.name} menciona '$it'")
            }
        }
    }

    @Test
    fun `media links are https and point to the license text`() {
        data.exercises.mapNotNull { it.media }.flatMap { it.images }.forEach { img ->
            assertTrue(img.url.startsWith("https://wger.de/"), img.url)
            assertTrue(img.sourceUrl.startsWith("https://wger.de/"), img.sourceUrl)
            assertTrue(img.licenseUrl.startsWith("https://creativecommons.org/"), img.licenseUrl)
        }
    }

    @Test
    fun `every strength exercise of the routine has its own animation`() {
        val animations = File("src/main/assets/exercises")
        val missing = data.routine.days.flatMap { it.exercises }
            .map { it.exercise }
            .filter { it.type == ExerciseType.STRENGTH }
            .filter { !File(animations, "${it.slug}.gif").isFile }
            .map { it.id }
            .distinct()
        assertTrue(missing.isEmpty(), "faltan animaciones para: $missing")
    }

    @Test
    fun `every non cardio exercise has substantial notes`() {
        val short = data.exercises
            .filter { it.type != ExerciseType.CARDIO }
            .filter { (it.notes?.trim()?.length ?: 0) < 80 }
            .map { "${it.slug} (${it.notes?.trim()?.length ?: 0})" }
        assertTrue(short.isEmpty(), "ejercicios con notas vacías o de menos de 80 caracteres: $short")
    }

    @Test
    fun `referenced gif slugs exist and no gif is orphaned`() {
        val animations = File("src/main/assets/exercises")
        val catalogSlugs = data.exercises.mapNotNull { it.slug }.toSet()
        val routineSlugs = data.routine.days.flatMap { it.exercises }
            .map { it.exercise }.filter { it.type == ExerciseType.STRENGTH }.mapNotNull { it.slug }.distinct()
        assertTrue(routineSlugs.isNotEmpty())
        val missing = routineSlugs.filter { !File(animations, "$it.gif").isFile }
        assertTrue(missing.isEmpty(), "slugs de la rutina sin GIF: $missing")
        val orphans = animations.listFiles { f -> f.extension == "gif" }!!
            .map { it.nameWithoutExtension }.filter { it !in catalogSlugs }
        assertTrue(orphans.isEmpty(), "GIF sin ejercicio en el catálogo: $orphans")
    }

    @Test
    fun `rest label formatting`() {
        assertEquals("45 s", CatalogParser.restLabel(45))
        assertEquals("2 min", CatalogParser.restLabel(120))
        assertEquals("30 s", CatalogParser.restLabel(30))
    }
}
