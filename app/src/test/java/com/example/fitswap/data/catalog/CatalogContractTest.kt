package com.example.fitswap.data.catalog

import com.example.fitswap.domain.model.ExerciseMechanics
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
    fun `catalog has 63 strength plus 7 mobility exercises with unique ids plus 2 cardio`() {
        val strength = data.exercises.filter { it.type == ExerciseType.STRENGTH }
        assertEquals(63, strength.size)
        assertEquals(7, data.exercises.count { it.type == ExerciseType.MOBILITY })
        assertEquals(data.exercises.size, data.exercises.map { it.id }.toSet().size)
        assertEquals(3, data.exercises.count { it.type == ExerciseType.CARDIO })
        assertEquals(73, data.exercises.size)
    }

    @Test
    fun `every strength exercise has mechanics and mobility and cardio have none`() {
        val strength = data.exercises.filter { it.type == ExerciseType.STRENGTH }
        assertTrue(strength.all { it.mechanics != null }, "faltan mechanics en: " + strength.filter { it.mechanics == null }.map { it.id })
        assertEquals(setOf(ExerciseMechanics.COMPOUND, ExerciseMechanics.ISOLATION), strength.mapNotNull { it.mechanics }.toSet())
        assertTrue(data.exercises.filter { it.type != ExerciseType.STRENGTH }.all { it.mechanics == null })
        // Una muestra conocida: el press inclinado es compuesto.
        assertEquals(ExerciseMechanics.COMPOUND, data.exercises.first { it.id == "incline-dumbbell-press" }.mechanics)
    }

    @Test
    fun `mobility block is optional warmup between the rowing cardio and the first strength exercise`() {
        val legsDays = setOf(java.time.DayOfWeek.WEDNESDAY, java.time.DayOfWeek.SATURDAY)
        val legs = listOf("hip-circle-standing", "leg-swing-side", "half-kneeling-hip-rock", "bodyweight-squat")
        val upper = listOf("arm-circles", "thoracic-rotation", "scapular-retraction")
        data.routine.days.forEach { day ->
            val types = day.exercises.map { it.exercise.type }
            val firstStrength = types.indexOf(ExerciseType.STRENGTH)
            val mobilityIdx = types.indices.filter { types[it] == ExerciseType.MOBILITY }
            // Contiguo, justo tras el calentamiento (índice 0) y antes de la primera de fuerza.
            assertEquals((1..mobilityIdx.size).toList(), mobilityIdx, day.id)
            assertEquals(mobilityIdx.size + 1, firstStrength, day.id)
            val expected = if (day.dayOfWeek in legsDays) legs else upper
            assertEquals(expected, day.exercises.filter { it.exercise.type == ExerciseType.MOBILITY }.map { it.exercise.slug }, day.id)
        }
    }

    @Test
    fun `mobility slots carry the dose as text and no sets weights or rest`() {
        val slots = data.routine.days.flatMap { it.exercises }.filter { it.exercise.type == ExerciseType.MOBILITY }
        assertEquals(2 * 4 + 4 * 3, slots.size)
        slots.forEach { re ->
            assertTrue(re.effectiveRepsLabel.isNotBlank(), re.id)
            assertEquals(0, re.approachSets, re.id)
            assertEquals("—", re.restLabel, re.id)
            assertTrue(!re.hasStructuredScheme && re.restSeconds == null && re.warmupStages.isEmpty() && re.cardioPhases.isEmpty(), re.id)
        }
        val dose = slots.first { it.exercise.slug == "hip-circle-standing" }.effectiveRepsLabel
        assertEquals("6-8 por pierna", dose)
        assertTrue(data.exercises.filter { it.type == ExerciseType.MOBILITY }.all { it.muscleGroup == "Movilidad" })
    }

    @Test
    fun `parser rejects inconsistent mobility blocks`() {
        fun routine(block: String) = """{"slug":"r","name":"R","days":[
            {"weekDay":"Lunes","slug":"monday","focus":"f","description":"d","blocks":[$block]}]}"""
        fun parse(block: String) = CatalogParser.parse(5, read("muscles.json"), read("exercises.json"), routine(block))
        val ids = rawIds()
        val mobilityId = ids.getValue("arm-circles")
        val strengthId = ids.getValue("incline-dumbbell-press")
        parse("""{"type":"mobility","order":1,"exerciseId":$mobilityId,"dose":"10"}""")
        // sin dosis
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { parse("""{"type":"mobility","order":1,"exerciseId":$mobilityId}""") }
        // bloque de movilidad que apunta a un ejercicio de fuerza
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { parse("""{"type":"mobility","order":1,"exerciseId":$strengthId,"dose":"10"}""") }
        // bloque de fuerza que apunta a un ejercicio de movilidad
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            parse("""{"type":"exercise","order":1,"exerciseId":$mobilityId,"sets":3,"reps":[8,10]}""")
        }
    }

    private fun rawIds(): Map<String, Int> =
        (kotlinx.serialization.json.Json.parseToJsonElement(read("exercises.json")) as kotlinx.serialization.json.JsonArray).associate { e ->
            val o = e as kotlinx.serialization.json.JsonObject
            (o.getValue("slug") as kotlinx.serialization.json.JsonPrimitive).content to
                (o.getValue("id") as kotlinx.serialization.json.JsonPrimitive).content.toInt()
        }

    @Test
    fun `warmup cardio is on the rowing machine and intervals stay on the treadmill`() {
        val byId = data.exercises.filter { it.type == ExerciseType.CARDIO }.associateBy { it.id }
        // Los ids internos son estables (cardio_sessions y respaldos los referencian).
        assertEquals(setOf("treadmill-warmup", "treadmill-intervals", "treadmill-walk"), byId.keys)
        val warmup = byId.getValue(CARDIO_WARMUP_ID)
        assertEquals("Calentamiento general", warmup.name)
        assertEquals("Máquina de cardio", warmup.equipment)
        val intervals = byId.getValue(CARDIO_INTERVALS_ID)
        assertEquals("Intervalos en cinta (tipo 4x4)", intervals.name)
        assertEquals("Cinta", intervals.equipment)
        val walk = byId.getValue(CARDIO_WALK_ID)
        assertEquals("Caminata en cinta", walk.name)
        assertEquals("Cinta", walk.equipment)
        // La caminata es alternativa de catálogo: ningún slot de la rutina la usa.
        assertTrue(data.routine.days.flatMap { it.exercises }.none { it.exercise.id == CARDIO_WALK_ID })
        // Cada slot de cardio apunta al ejercicio que corresponde a su posición.
        data.routine.days.forEach { day ->
            assertEquals(CARDIO_WARMUP_ID, day.exercises.first().exercise.id, day.id)
            assertEquals(CARDIO_INTERVALS_ID, day.exercises.last().exercise.id, day.id)
        }
    }

    @Test
    fun `catalog version is 6`() {
        assertEquals(6, data.version)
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
            } else if (re.exercise.type == ExerciseType.MOBILITY) {
                assertTrue(re.effectiveRepsLabel.isNotBlank(), re.id)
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
        assertTrue(raw.size >= 60, "se esperaban ~63 ejercicios, hay ${raw.size}")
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
    fun `every strength and mobility exercise of the routine has its own animation`() {
        val animations = File("src/main/assets/exercises")
        val missing = data.routine.days.flatMap { it.exercises }
            .map { it.exercise }
            .filter { it.type != ExerciseType.CARDIO }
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
            .map { it.exercise }.filter { it.type != ExerciseType.CARDIO }.mapNotNull { it.slug }.distinct()
        assertTrue(routineSlugs.isNotEmpty())
        val missing = routineSlugs.filter { !File(animations, "$it.gif").isFile }
        assertTrue(missing.isEmpty(), "slugs de la rutina sin GIF: $missing")
        val orphans = animations.listFiles { f -> f.extension == "gif" }!!
            .map { it.nameWithoutExtension }.filter { it !in catalogSlugs }
        assertTrue(orphans.isEmpty(), "GIF sin ejercicio en el catálogo: $orphans")
    }

    @Test
    fun `unknown cardio machine or mixed machines for one cardio id are rejected`() {
        fun routine(m1: String, m2: String) = """{"slug":"r","name":"R","days":[
            {"weekDay":"Lunes","slug":"monday","focus":"f","description":"d","blocks":[
              {"type":"cardio","order":1,"position":"start","protocol":{"type":"warmup","machine":"$m1","totalMin":5,"phases":[{"phase":"warmup","min":5,"rpe":3}]}}]},
            {"weekDay":"Martes","slug":"tuesday","focus":"f","description":"d","blocks":[
              {"type":"cardio","order":1,"position":"start","protocol":{"type":"warmup","machine":"$m2","totalMin":5,"phases":[{"phase":"warmup","min":5,"rpe":3}]}}]}]}"""
        fun parse(routineJson: String) = CatalogParser.parse(4, read("muscles.json"), read("exercises.json"), routineJson)
        parse(routine("rowing-machine", "rowing-machine"))
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { parse(routine("rowing-machine", "treadmill")) }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { parse(routine("elliptical", "elliptical")) }
    }

    @Test
    fun `rest label formatting`() {
        assertEquals("45 s", CatalogParser.restLabel(45))
        assertEquals("2 min", CatalogParser.restLabel(120))
        assertEquals("30 s", CatalogParser.restLabel(30))
    }
}
