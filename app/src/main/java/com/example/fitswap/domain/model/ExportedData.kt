package com.example.fitswap.domain.model

import java.time.LocalDate
import kotlinx.serialization.Serializable

/**
 * Versión actual del formato de respaldo. Historial del formato:
 *
 * - **1** (archivos sin campo `formatVersion`): rutinas, historial, notas y ajustes.
 * - **2**: agrega ejercicios del usuario (creados o editados) y sus alternativas, decisiones de
 *   progresión, sesiones de cardio, mediciones corporales, perfil corporal y galería del usuario.
 *
 * Reglas de compatibilidad: un archivo de versión **menor o igual** se importa (los campos que no
 * existían toman su valor por defecto y, al importar una v1, esas secciones no se tocan); un
 * archivo de versión **mayor** se rechaza sin modificar nada (ver `BackupCodec`).
 */
const val CURRENT_BACKUP_FORMAT_VERSION = 2

/**
 * Formato de exportación/importación (Herramientas). Incluye todos los datos durables del usuario.
 * Deliberadamente **no** incluye `SetRepository` (series de un entrenamiento en curso) ni las
 * sustituciones de `WorkoutSessionRepository` — son estado de sesión efímero — ni el catálogo base
 * completo (se vuelve a sembrar desde los assets): de `exercises` solo viajan los ejercicios
 * creados por el usuario o los del catálogo que el usuario editó.
 *
 * **Galería:** [galleryItems] conserva las `uri` tal cual (`content://...` del selector del
 * sistema). En otro dispositivo, o tras reinstalar la app, esas URIs pueden no ser válidas (el
 * permiso de lectura no viaja con el archivo y el medio puede no existir); el dato se conserva
 * igualmente y la UI debe tolerar medios que no se pueden abrir. El respaldo NO incluye los bytes
 * de las fotos/videos.
 */
@Serializable
data class ExportedData(
    /** Ausente en los archivos antiguos (se considera 1). Al exportar se escribe siempre. */
    val formatVersion: Int = 1,
    val routines: List<Routine>,
    val history: List<HistoryPoint>,
    val notes: List<Note>,
    val settings: AppSettings,
    // --- v2 ---
    val exercises: List<ExportedExercise> = emptyList(),
    val exerciseAlternatives: List<ExportedAlternative> = emptyList(),
    val progression: List<ExportedProgression> = emptyList(),
    val cardioSessions: List<CardioSession> = emptyList(),
    val bodyMeasurements: List<BodyMeasurementEntry> = emptyList(),
    val bodyProfile: BodyProfile = BodyProfile(),
    val galleryItems: List<GalleryItem> = emptyList(),
)

/** Ejercicio creado por el usuario (`source` = "USER") o del catálogo editado por el usuario. */
@Serializable
data class ExportedExercise(
    val exercise: Exercise,
    /** "USER" o "CATALOG" (ver `SOURCE_USER`/`SOURCE_CATALOG`). */
    val source: String = "USER",
    val userEdited: Boolean = false,
)

/** Arista dirigida "[altExerciseId] es alternativa de [exerciseId]" que involucra a un ejercicio exportado. */
@Serializable
data class ExportedAlternative(val exerciseId: String, val altExerciseId: String)

/** Última decisión de progresión (UP/SAME/DOWN) de un ejercicio — define el peso de trabajo. */
@Serializable
data class ExportedProgression(
    val exerciseId: String,
    val decision: ProgressionDecision,
    @Serializable(with = LocalDateSerializer::class)
    val date: LocalDate,
)
