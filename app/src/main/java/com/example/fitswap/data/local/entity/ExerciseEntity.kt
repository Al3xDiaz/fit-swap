package com.example.fitswap.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.ExerciseMedia
import com.example.fitswap.domain.model.ExerciseType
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
    /** Slugs de músculos primarios (`muscles.json`), separados por coma vía [StringListConverter]. */
    val primaryMuscles: List<String> = emptyList(),
    /** [com.example.fitswap.domain.model.ExerciseMedia] serializado como JSON, o nulo. */
    val mediaJson: String? = null,
    /** [SOURCE_CATALOG] o [SOURCE_USER]. */
    val source: String = SOURCE_USER,
    /** El usuario editó un ejercicio de catálogo: las actualizaciones del catálogo no lo pisan. */
    val userEdited: Boolean = false,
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
)

/** [Exercise.tags] es casi siempre vacía o de un elemento — se guarda como CSV, no como tabla aparte. */
class StringListConverter {
    @TypeConverter
    fun fromList(tags: List<String>): String = tags.joinToString(",")

    @TypeConverter
    fun toList(csv: String): List<String> = if (csv.isEmpty()) emptyList() else csv.split(",")
}
