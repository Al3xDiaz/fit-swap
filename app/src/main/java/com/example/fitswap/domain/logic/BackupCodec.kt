package com.example.fitswap.domain.logic

import com.example.fitswap.domain.model.CURRENT_BACKUP_FORMAT_VERSION
import com.example.fitswap.domain.model.ExportedData
import com.example.fitswap.domain.model.MAX_CARDIO_GRACE_SECONDS
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/** Error de un respaldo; [message] ya está en español y es apto para mostrar al usuario. */
open class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** El archivo no se puede interpretar o no es válido (no se modificó ningún dato). */
class BackupFormatException(message: String, cause: Throwable? = null) : BackupException(message, cause)

/** El archivo es de una versión de formato más nueva que la soportada por esta app. */
class BackupVersionException(val fileVersion: Int) : BackupException(
    "El archivo es de una versión más nueva de la app (formato $fileVersion; esta app entiende hasta " +
        "el $CURRENT_BACKUP_FORMAT_VERSION). Actualiza FitSwap para importarlo.",
)

/**
 * Serialización y **validación previa** del respaldo. Todo se valida antes de tocar la base de
 * datos: JSON inválido, versión futura y valores absurdos se rechazan sin modificar nada.
 *
 * `ignoreUnknownKeys` permite que un archivo de la misma versión mayor con campos extra siga
 * leyéndose; la versión se comprueba **antes** de decodificar, así un archivo futuro cuyo esquema
 * cambió incompatiblemente recibe el mensaje de "versión más nueva" y no un error críptico.
 */
object BackupCodec {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(data: ExportedData): String =
        json.encodeToString(ExportedData.serializer(), data.copy(formatVersion = CURRENT_BACKUP_FORMAT_VERSION))

    /** @throws BackupException (con mensaje en español) si el texto no es un respaldo importable. */
    fun decode(text: String): ExportedData {
        val root = try {
            json.parseToJsonElement(text)
        } catch (e: Exception) {
            throw BackupFormatException("el archivo no es un JSON válido", e)
        }
        if (root !is JsonObject) throw BackupFormatException("el archivo no es un respaldo de FitSwap")

        val versionElement = root["formatVersion"]
        val fileVersion = when {
            versionElement == null -> 1 // formato antiguo, anterior a la versión explícita
            versionElement is JsonPrimitive && !versionElement.isString && versionElement.intOrNull != null ->
                versionElement.intOrNull!!
            else -> throw BackupFormatException("el campo formatVersion no es un número válido")
        }
        if (fileVersion < 1) throw BackupFormatException("versión de formato inválida ($fileVersion)")
        if (fileVersion > CURRENT_BACKUP_FORMAT_VERSION) throw BackupVersionException(fileVersion)

        val data = try {
            json.decodeFromJsonElement(ExportedData.serializer(), root)
        } catch (e: Exception) {
            throw BackupFormatException("el archivo está incompleto o tiene un formato inesperado", e)
        }
        validate(data)
        return data
    }

    /** Comprobaciones de consistencia que no dependen de la base de datos. */
    fun validate(data: ExportedData) {
        fun require(ok: Boolean, what: () -> String) {
            if (!ok) throw BackupFormatException("datos inválidos en el archivo: ${what()}")
        }
        fun finite(v: Double) = !v.isNaN() && !v.isInfinite()

        require(data.settings.cardioGraceSeconds in 0..MAX_CARDIO_GRACE_SECONDS) {
            "cuenta atrás del cardio (${data.settings.cardioGraceSeconds} s)"
        }
        data.history.forEach {
            require(it.id.isNotBlank() && it.exerciseId.isNotBlank()) { "serie del historial sin id" }
            require(it.reps >= 0 && finite(it.weightKg) && it.weightKg >= 0) { "serie del historial ${it.id}" }
        }
        data.notes.forEach { require(it.id.isNotBlank() && it.exerciseId.isNotBlank()) { "nota sin id" } }
        data.routines.forEach { require(it.id.isNotBlank()) { "rutina sin id" } }
        data.exercises.forEach {
            require(it.exercise.id.isNotBlank()) { "ejercicio sin id" }
            require(it.source == "USER" || it.source == "CATALOG") { "origen de ejercicio '${it.source}'" }
        }
        data.cardioSessions.forEach {
            require(it.id.isNotBlank() && it.exerciseId.isNotBlank()) { "sesión de cardio sin id" }
            require(it.durationSeconds >= 0) { "duración de cardio ${it.id}" }
        }
        data.bodyMeasurements.forEach {
            require(it.id.isNotBlank()) { "medición sin id" }
            require(finite(it.weightKg) && it.weightKg > 0) { "peso corporal de la medición ${it.id}" }
        }
        data.bodyProfile.heightCm?.let { require(finite(it) && it > 0) { "altura del perfil" } }
        data.galleryItems.forEach {
            require(it.id.isNotBlank() && it.exerciseId.isNotBlank()) { "elemento de galería sin id" }
        }
        data.progression.forEach { require(it.exerciseId.isNotBlank()) { "progresión sin ejercicio" } }
    }
}
