package com.example.fitswap.data.catalog

import com.example.fitswap.domain.model.CardioPhase
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.ExerciseType
import com.example.fitswap.domain.model.Routine
import com.example.fitswap.domain.model.RoutineDay
import com.example.fitswap.domain.model.RoutineExercise
import com.example.fitswap.domain.model.WarmupStage
import java.time.DayOfWeek
import java.util.Locale
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Catálogo ya traducido al dominio: ejercicios (incluye los de cardio sintéticos), aristas de
 * alternativas (en las dos direcciones) y la rutina. */
data class CatalogData(
    val version: Int,
    val exercises: List<Exercise>,
    /** Pares (ejercicio, alternativa), ya simétricos y sin autorreferencias. */
    val alternatives: List<Pair<String, String>>,
    val routine: Routine,
)

/**
 * Ids internos de los dos ejercicios de cardio. Son **estables** aunque la máquina cambie (el
 * calentamiento hoy es en remo): `cardio_sessions.exerciseId` los referencia con `ON DELETE
 * CASCADE` y los respaldos exportados también, así que renombrar el id huérfanaría o borraría el
 * historial de cardio. Lo que varía con `protocol.machine` es solo el nombre visible y el equipo.
 */
const val CARDIO_WARMUP_ID = "treadmill-warmup"
const val CARDIO_INTERVALS_ID = "treadmill-intervals"

/** Máquina de cardio del catálogo: etiqueta para el nombre ("... en cinta") y equipo visible. */
internal data class CardioMachine(val nameSuffix: String, val equipment: String)

internal val cardioMachines = mapOf(
    "treadmill" to CardioMachine("cinta", "Cinta"),
    "rowing-machine" to CardioMachine("remo", "Máquina de remo"),
)

/** Ejercicio de cardio (id estable) según el tipo de protocolo y su `machine`. */
internal fun cardioExerciseFor(protocolType: String, machine: String): Exercise {
    val m = requireNotNull(cardioMachines[machine]) { "máquina de cardio desconocida '$machine'" }
    return if (protocolType == "warmup") {
        Exercise(CARDIO_WARMUP_ID, "Calentamiento en ${m.nameSuffix}", "Cardio", m.equipment,
            tags = listOf("calentamiento"), type = ExerciseType.CARDIO, slug = CARDIO_WARMUP_ID)
    } else {
        Exercise(CARDIO_INTERVALS_ID, "Intervalos en ${m.nameSuffix}", "Cardio", m.equipment,
            type = ExerciseType.CARDIO, slug = CARDIO_INTERVALS_ID)
    }
}

/**
 * Parser/mapeador puro (sin Android) de los JSON del catálogo, para poder probarlo en JVM contra
 * los archivos reales (ver `CatalogContractTest`). Lanza [IllegalArgumentException] ante datos
 * inconsistentes (ids rotos, alternativas inexistentes) en vez de sembrar una base a medias.
 */
object CatalogParser {

    private val json = Json { ignoreUnknownKeys = true }

    fun parseVersion(versionJson: String): Int =
        json.decodeFromString(CatalogVersionDto.serializer(), versionJson).version

    fun parse(
        version: Int,
        musclesJson: String,
        exercisesJson: String,
        routineJson: String,
    ): CatalogData {
        val muscles = json.decodeFromString(ListSerializer(CatalogMuscleDto.serializer()), musclesJson)
        val dtos = json.decodeFromString(ListSerializer(CatalogExerciseDto.serializer()), exercisesJson)
        val routineDto = json.decodeFromString(CatalogRoutineDto.serializer(), routineJson)

        val muscleNames = muscles.associate { it.slug to it.name }
        val slugById = dtos.associate { it.id to it.slug }
        require(slugById.size == dtos.size) { "ids de ejercicio repetidos en exercises.json" }
        require(dtos.map { it.slug }.toSet().size == dtos.size) { "slugs de ejercicio repetidos" }

        val strengthExercises = dtos.map { dto ->
            dto.primaryMuscles.forEach { require(it in muscleNames) { "músculo desconocido '$it' en ${dto.slug}" } }
            Exercise(
                id = dto.slug,
                name = dto.name,
                muscleGroup = dto.primaryMuscles.take(2).joinToString(" / ") { muscleNames.getValue(it) },
                equipment = equipmentLabel(dto.equipment),
                type = ExerciseType.STRENGTH,
                slug = dto.slug,
                notes = dto.notes,
                primaryMuscles = dto.primaryMuscles,
                media = dto.media,
            )
        }
        // Los ejercicios de cardio salen de la máquina declarada en la rutina; cada id debe usar
        // una sola máquina en todos los días (si no, el nombre/equipo del ejercicio sería ambiguo).
        val cardioExercises = cardioExercisesOf(routineDto)

        val alternatives = dtos.flatMap { dto ->
            dto.alternatives.flatMap { altId ->
                val altSlug = requireNotNull(slugById[altId]) { "alternativa inexistente $altId en ${dto.slug}" }
                require(altSlug != dto.slug) { "${dto.slug} se lista como alternativa de sí mismo" }
                listOf(dto.slug to altSlug, altSlug to dto.slug)
            }
        }.distinct()

        val exerciseBySlug = strengthExercises.associateBy { it.slug!! }
        val dtoBySlug = dtos.associateBy { it.slug }
        val days = routineDto.days.map { day -> mapDay(routineDto.slug, day, slugById, exerciseBySlug, dtoBySlug) }

        return CatalogData(
            version = version,
            exercises = strengthExercises + cardioExercises,
            alternatives = alternatives,
            routine = Routine(id = routineDto.slug, name = routineDto.name, days = days, isDefault = true),
        )
    }

    private fun cardioExercisesOf(routineDto: CatalogRoutineDto): List<Exercise> {
        val protocols = routineDto.days.flatMap { it.blocks }.filter { it.type == "cardio" }
            .mapNotNull { it.protocol }
        val byType = protocols.groupBy { if (it.type == "warmup") "warmup" else "intervals" }
        return listOf("warmup", "intervals").map { type ->
            val machines = byType[type].orEmpty().map { it.machine }.distinct()
            require(machines.size <= 1) { "el cardio '$type' mezcla máquinas distintas: $machines" }
            cardioExerciseFor(type, machines.firstOrNull() ?: "treadmill")
        }
    }

    private fun mapDay(
        routineSlug: String,
        day: CatalogDayDto,
        slugById: Map<Int, String>,
        exerciseBySlug: Map<String, Exercise>,
        dtoBySlug: Map<String, CatalogExerciseDto>,
    ): RoutineDay {
        val dayId = "$routineSlug-${day.slug}"
        val ordered = day.blocks.sortedBy { it.order }
        val exercises = ordered.map { block ->
            when (block.type) {
                "cardio" -> cardioExercise(dayId, block)
                "exercise" -> strengthExercise(dayId, block, slugById, exerciseBySlug, dtoBySlug)
                else -> throw IllegalArgumentException("tipo de bloque desconocido '${block.type}' en ${day.slug}")
            }
        }
        return RoutineDay(
            id = dayId,
            name = day.description.substringBefore(":").trim().ifEmpty { day.focus },
            exercises = exercises,
            dayOfWeek = DayOfWeek.valueOf(day.slug.uppercase(Locale.ROOT)),
        )
    }

    private fun cardioExercise(dayId: String, block: CatalogBlockDto): RoutineExercise {
        val protocol = requireNotNull(block.protocol) { "bloque de cardio sin protocolo en $dayId" }
        val position = requireNotNull(block.position) { "bloque de cardio sin position en $dayId" }
        val exercise = cardioExerciseFor(protocol.type, protocol.machine)
        return RoutineExercise(
            id = "$dayId-cardio-$position",
            exercise = exercise,
            approachSets = 0,
            effectiveSets = 1,
            effectiveRepsLabel = "${protocol.totalMin} min",
            restLabel = "—",
            cardioPhases = protocol.phases.map { CardioPhase(it.phase, it.min, it.rpe) },
        )
    }

    private fun strengthExercise(
        dayId: String,
        block: CatalogBlockDto,
        slugById: Map<Int, String>,
        exerciseBySlug: Map<String, Exercise>,
        dtoBySlug: Map<String, CatalogExerciseDto>,
    ): RoutineExercise {
        val slug = requireNotNull(slugById[block.exerciseId]) { "exerciseId ${block.exerciseId} no existe (día $dayId)" }
        val exercise = exerciseBySlug.getValue(slug)
        val dto = dtoBySlug.getValue(slug)
        require(block.reps.size == 2 && block.reps[0] <= block.reps[1]) { "rango de reps inválido en $slug" }
        val seconds = dto.repUnit == "seconds"
        val warmups = block.warmupSets.map { WarmupStage(it.reps, it.pctWorking) }
        return RoutineExercise(
            id = "$dayId-$slug",
            exercise = exercise,
            approachSets = warmups.size,
            effectiveSets = block.sets,
            effectiveRepsLabel = "${block.reps[0]}–${block.reps[1]}" + if (seconds) " s" else "",
            approachGuideline = warmups.takeIf { it.isNotEmpty() }
                ?.joinToString(" · ") { "${it.reps} reps al ${it.pctWorking}%" },
            restLabel = block.restSec?.let(::restLabel) ?: "—",
            usesStraps = dto.accessories.any { it.slug == "straps" && it.use == "recommended" },
            notes = dto.notes,
            repsMin = block.reps[0],
            repsMax = block.reps[1],
            rirMin = block.rir.getOrNull(0),
            rirMax = block.rir.getOrNull(1),
            lastSetRir = block.lastSetRir,
            restSeconds = block.restSec,
            warmupStages = warmups,
        )
    }

    internal fun restLabel(seconds: Int): String = when {
        seconds < 60 -> "$seconds s"
        seconds % 60 == 0 -> "${seconds / 60} min"
        else -> String.format(Locale.forLanguageTag("es"), "%.1f min", seconds / 60.0)
    }

    private val equipmentLabels = mapOf(
        "assisted-machine" to "Máquina asistida",
        "barbell" to "Barra",
        "bench" to "Banco",
        "bodyweight" to "Peso corporal",
        "cable" to "Polea",
        "dumbbells" to "Mancuernas",
        "ez-bar" to "Barra Z",
        "flat-bench" to "Banco plano",
        "incline-bench" to "Banco inclinado",
        "machine" to "Máquina",
        "parallel-bars" to "Paralelas",
        "pull-up-bar" to "Barra de dominadas",
        "smith-machine" to "Máquina Smith",
    )
    private val benchSlugs = setOf("bench", "flat-bench", "incline-bench")

    internal fun equipmentLabel(slugs: List<String>): String {
        val main = slugs.filter { it !in benchSlugs }.ifEmpty { slugs }
        return main.joinToString(" / ") { equipmentLabels[it] ?: it }
    }
}
