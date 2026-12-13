package com.example.fitswap.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.ExerciseMechanics
import com.example.fitswap.domain.model.ExerciseMedia
import com.example.fitswap.domain.model.ExerciseType
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val muscleGroup: String,
    val equipment: String,
    val tags: List<String>,
    val type: ExerciseType = ExerciseType.STRENGTH,
    /** Slug del catálogo (único entre ejercicios de catálogo); nulo para ejercicios del usuario. */
    val slug: String? = null,
    val notes: String? = null,
    /** Slugs de músculos primarios (`muscles.json`), vía [StringListConverter]. */
    val primaryMuscles: List<String> = emptyList(),
    /** [com.example.fitswap.domain.model.ExerciseMedia] serializado como JSON, o nulo. */
    val mediaJson: String? = null,
    /** [SOURCE_CATALOG] o [SOURCE_USER]. */
    val source: String = SOURCE_USER,
    /** El usuario editó un ejercicio de catálogo: las actualizaciones del catálogo no lo pisan. */
    val userEdited: Boolean = false,
    /** `compound`/`isolation` del catálogo (ver [ExerciseMechanics.code]), o nulo si se desconoce.
     * Columna nueva de la v8 (migración 7→8). */
    val mechanics: String? = null,
)

const val SOURCE_CATALOG = "CATALOG"
const val SOURCE_USER = "USER"

private val mediaJsonCodec = Json { ignoreUnknownKeys = true }

fun ExerciseEntity.toDomain(): Exercise = Exercise(
    id = id,
    name = name,
    muscleGroup = muscleGroup,
    equipment = equipment,
    tags = tags,
    type = type,
    slug = slug,
    notes = notes,
    primaryMuscles = primaryMuscles,
    media = mediaJson?.let { runCatching { mediaJsonCodec.decodeFromString<ExerciseMedia>(it) }.getOrNull() },
    mechanics = ExerciseMechanics.fromCode(mechanics),
)

fun Exercise.toEntity(source: String = SOURCE_USER, userEdited: Boolean = false): ExerciseEntity = ExerciseEntity(
    id = id,
    name = name,
    muscleGroup = muscleGroup,
    equipment = equipment,
    tags = tags,
    type = type,
    slug = slug,
    notes = notes,
    primaryMuscles = primaryMuscles,
    mediaJson = media?.let { mediaJsonCodec.encodeToString(it) },
    source = source,
    userEdited = userEdited,
    mechanics = mechanics?.code,
)

/**
 * [Exercise.tags] y los músculos son listas cortas — se guardan en una sola columna de texto.
 * Formato nuevo: arreglo JSON (tolera comas dentro de los valores). Formato antiguo: valores
 * separados por coma; se sigue leyendo para no requerir migración de datos. La lista vacía se
 * guarda como cadena vacía en ambos formatos.
 */
class StringListConverter {
    @TypeConverter
    fun fromList(tags: List<String>): String =
        if (tags.isEmpty()) "" else listJson.encodeToString(ListSerializer(String.serializer()), tags)

    @TypeConverter
    fun toList(stored: String): List<String> {
        if (stored.isEmpty()) return emptyList()
        if (stored.startsWith("[")) {
            runCatching { listJson.decodeFromString(ListSerializer(String.serializer()), stored) }
                .getOrNull()?.let { return it }
        }
        return stored.split(",")
    }
}

private val listJson = Json
