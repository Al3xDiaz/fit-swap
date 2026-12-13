package com.example.fitswap.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.fitswap.domain.model.CardioPhase
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.Routine
import com.example.fitswap.domain.model.RoutineDay
import com.example.fitswap.domain.model.RoutineExercise
import com.example.fitswap.domain.model.WarmupStage
import java.time.DayOfWeek

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isDefault: Boolean,
)

@Entity(
    tableName = "routine_days",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("routineId")],
)
data class RoutineDayEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val name: String,
    /** Nombre del enum [DayOfWeek], o nulo para días de rutinas de un solo día. */
    val dayOfWeek: String?,
    val orderIndex: Int,
)

@Entity(
    tableName = "routine_exercises",
    foreignKeys = [
        ForeignKey(
            entity = RoutineDayEntity::class,
            parentColumns = ["id"],
            childColumns = ["dayId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
        ),
    ],
    indices = [Index("dayId"), Index("exerciseId")],
)
data class RoutineExerciseEntity(
    @PrimaryKey val id: String,
    val dayId: String,
    val exerciseId: String,
    val approachSets: Int,
    val effectiveSets: Int,
    val effectiveRepsLabel: String,
    val approachGuideline: String?,
    val restLabel: String,
    val usesStraps: Boolean,
    val notes: String?,
    val orderIndex: Int,
    val repsMin: Int? = null,
    val repsMax: Int? = null,
    val rirMin: Int? = null,
    val rirMax: Int? = null,
    val lastSetRir: Int? = null,
    val restSeconds: Int? = null,
    /** Series de calentamiento como "reps@pct;reps@pct" (ver [encodeWarmupStages]). */
    val warmupStages: String? = null,
    /** Fases de cardio como "fase:min:rpe;..." (ver [encodeCardioPhases]). */
    val cardioPhases: String? = null,
)

internal fun List<WarmupStage>.encodeWarmupStages(): String? =
    takeIf { it.isNotEmpty() }?.joinToString(";") { "${it.reps}@${it.pctWorking}" }

internal fun String?.decodeWarmupStages(): List<WarmupStage> =
    this?.split(";")?.mapNotNull { part ->
        val (reps, pct) = part.split("@").takeIf { it.size == 2 } ?: return@mapNotNull null
        WarmupStage(reps.toIntOrNull() ?: return@mapNotNull null, pct.toIntOrNull() ?: return@mapNotNull null)
    }.orEmpty()

internal fun List<CardioPhase>.encodeCardioPhases(): String? =
    takeIf { it.isNotEmpty() }?.joinToString(";") { "${it.phase}:${it.min}:${it.rpe}" }

internal fun String?.decodeCardioPhases(): List<CardioPhase> =
    this?.split(";")?.mapNotNull { part ->
        val p = part.split(":").takeIf { it.size == 3 } ?: return@mapNotNull null
        CardioPhase(p[0], p[1].toIntOrNull() ?: return@mapNotNull null, p[2].toIntOrNull() ?: return@mapNotNull null)
    }.orEmpty()

fun RoutineExerciseEntity.toDomain(exercise: Exercise): RoutineExercise = RoutineExercise(
    id = id,
    exercise = exercise,
    approachSets = approachSets,
    effectiveSets = effectiveSets,
    effectiveRepsLabel = effectiveRepsLabel,
    approachGuideline = approachGuideline,
    restLabel = restLabel,
    usesStraps = usesStraps,
    notes = notes,
    repsMin = repsMin,
    repsMax = repsMax,
    rirMin = rirMin,
    rirMax = rirMax,
    lastSetRir = lastSetRir,
    restSeconds = restSeconds,
    warmupStages = warmupStages.decodeWarmupStages(),
    cardioPhases = cardioPhases.decodeCardioPhases(),
)

fun RoutineDayEntity.toDomain(exercises: List<RoutineExercise>): RoutineDay = RoutineDay(
    id = id,
    name = name,
    exercises = exercises,
    dayOfWeek = dayOfWeek?.let { DayOfWeek.valueOf(it) },
)

fun RoutineEntity.toDomain(days: List<RoutineDay>): Routine = Routine(
    id = id,
    name = name,
    days = days,
    isDefault = isDefault,
)

/** Todas las [Exercise] embebidas en los `RoutineExercise` de una rutina, sin duplicados por id. */
fun Routine.embeddedExercises(): List<Exercise> =
    days.flatMap { day -> day.exercises.map { it.exercise } }.distinctBy { it.id }

/**
 * Aplana una [Routine] a sus tres tablas normalizadas, calculando `orderIndex` desde el orden de
 * las listas — usado tanto por el seed inicial (`DatabaseSeeder`) como por `replaceRoutines`
 * (import de Herramientas), para no repetir esta lógica dos veces.
 */
fun Routine.toEntities(): Triple<RoutineEntity, List<RoutineDayEntity>, List<RoutineExerciseEntity>> {
    val routineEntity = RoutineEntity(id = id, name = name, isDefault = isDefault)
    val dayEntities = mutableListOf<RoutineDayEntity>()
    val routineExerciseEntities = mutableListOf<RoutineExerciseEntity>()
    days.forEachIndexed { dayIndex, day ->
        dayEntities += RoutineDayEntity(
            id = day.id,
            routineId = id,
            name = day.name,
            dayOfWeek = day.dayOfWeek?.name,
            orderIndex = dayIndex,
        )
        day.exercises.forEachIndexed { exerciseIndex, routineExercise ->
            routineExerciseEntities += RoutineExerciseEntity(
                id = routineExercise.id,
                dayId = day.id,
                exerciseId = routineExercise.exercise.id,
                approachSets = routineExercise.approachSets,
                effectiveSets = routineExercise.effectiveSets,
                effectiveRepsLabel = routineExercise.effectiveRepsLabel,
                approachGuideline = routineExercise.approachGuideline,
                restLabel = routineExercise.restLabel,
                usesStraps = routineExercise.usesStraps,
                notes = routineExercise.notes,
                orderIndex = exerciseIndex,
                repsMin = routineExercise.repsMin,
                repsMax = routineExercise.repsMax,
                rirMin = routineExercise.rirMin,
                rirMax = routineExercise.rirMax,
                lastSetRir = routineExercise.lastSetRir,
                restSeconds = routineExercise.restSeconds,
                warmupStages = routineExercise.warmupStages.encodeWarmupStages(),
                cardioPhases = routineExercise.cardioPhases.encodeCardioPhases(),
            )
        }
    }
    return Triple(routineEntity, dayEntities, routineExerciseEntities)
}
