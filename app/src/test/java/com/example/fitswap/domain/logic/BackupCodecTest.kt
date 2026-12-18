package com.example.fitswap.domain.logic

import com.example.fitswap.domain.model.AppSettings
import com.example.fitswap.domain.model.AppTheme
import com.example.fitswap.domain.model.BiologicalSex
import com.example.fitswap.domain.model.BodyMeasurementEntry
import com.example.fitswap.domain.model.BodyProfile
import com.example.fitswap.domain.model.CardioSession
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.ExerciseType
import com.example.fitswap.domain.model.ExportedAlternative
import com.example.fitswap.domain.model.ExportedData
import com.example.fitswap.domain.model.ExportedExercise
import com.example.fitswap.domain.model.ExportedProgression
import com.example.fitswap.domain.model.GalleryItem
import com.example.fitswap.domain.model.HistoryPoint
import com.example.fitswap.domain.model.Note
import com.example.fitswap.domain.model.ProgressionDecision
import com.example.fitswap.domain.model.SetType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupCodecTest {

    private val day = LocalDate.of(2026, 9, 1)

    /** Un respaldo con al menos un elemento de cada tipo de dato. */
    private fun fullData() = ExportedData(
        formatVersion = 2,
        routines = emptyList(),
        history = listOf(HistoryPoint("h1", "mi-ejercicio", day, SetType.EFFECTIVE, 8, 62.5)),
        notes = listOf(Note("mi-ejercicio|$day", "mi-ejercicio", day, "buena técnica")),
        settings = AppSettings(theme = AppTheme.DARK, restTimerSeconds = 120),
        exercises = listOf(
            ExportedExercise(
                Exercise("mi-ejercicio", "Mi ejercicio", "Pecho", "Mancuernas", tags = listOf("a", "b,c")),
                source = "USER",
            ),
            ExportedExercise(
                Exercise("press-banca", "Press banca editado", "Pecho", "Barra", slug = "bench-press"),
                source = "CATALOG",
                userEdited = true,
            ),
        ),
        exerciseAlternatives = listOf(ExportedAlternative("mi-ejercicio", "press-banca")),
        progression = listOf(ExportedProgression("mi-ejercicio", ProgressionDecision.UP, day)),
        cardioSessions = listOf(CardioSession("c1", "cinta", day, 1800, 5.2, 140, 300)),
        bodyMeasurements = listOf(BodyMeasurementEntry("m1", day, 80.5, waistCm = 85.0, wristCm = 17.0)),
        bodyProfile = BodyProfile(BiologicalSex.FEMALE, 168.0),
        galleryItems = listOf(GalleryItem("g1", "mi-ejercicio", "content://media/external/images/1", false)),
    )

    @Test
    fun `round trip conserva todos los tipos de dato y escribe la version actual`() {
        val text = BackupCodec.encode(fullData())
        assertTrue(text.contains("\"formatVersion\": 2"))
        assertEquals(fullData(), BackupCodec.decode(text))
    }

    @Test
    fun `un json v1 literal sin formatVersion se importa con secciones nuevas vacias`() {
        val v1 = """
            {
              "routines": [],
              "history": [
                {"id": "h1", "exerciseId": "press-de-pecho", "date": "2026-08-30",
                 "type": "EFFECTIVE", "reps": 10, "weightKg": 50.0}
              ],
              "notes": [
                {"id": "press-de-pecho|2026-08-30", "exerciseId": "press-de-pecho",
                 "date": "2026-08-30", "text": "nota vieja"}
              ],
              "settings": {"theme": "DARK", "restTimerSeconds": 75}
            }
        """.trimIndent()

        val data = BackupCodec.decode(v1)

        assertEquals(1, data.formatVersion)
        assertEquals(1, data.history.size)
        assertEquals(50.0, data.history.single().weightKg, 0.0)
        assertEquals("nota vieja", data.notes.single().text)
        assertEquals(AppTheme.DARK, data.settings.theme)
        assertEquals(75, data.settings.restTimerSeconds)
        assertTrue(data.exercises.isEmpty() && data.progression.isEmpty() && data.cardioSessions.isEmpty())
        assertTrue(data.bodyMeasurements.isEmpty() && data.galleryItems.isEmpty())
        assertEquals(BodyProfile(), data.bodyProfile)
    }

    @Test
    fun `un respaldo viejo con media wger en un ejercicio se importa ignorando ese campo`() {
        val text = """{"formatVersion": 2, "routines": [], "history": [], "notes": [], "settings": {},
            "exercises": [{"exercise": {"id": "press-inclinado", "name": "Press inclinado",
              "muscleGroup": "Pecho", "equipment": "Mancuernas", "slug": "incline-press",
              "media": {"match": "exact", "images": [{"url": "https://wger.de/x.png", "author": "Everkinetic",
                "license": "CC-BY-SA-3.0", "licenseUrl": "https://creativecommons.org/licenses/by-sa/3.0/",
                "sourceUrl": "https://wger.de/en/exercise/537/view/"}]}},
              "source": "CATALOG"}]}"""
        val exercise = BackupCodec.decode(text).exercises.single().exercise
        assertEquals("press-inclinado", exercise.id)
        assertEquals("incline-press", exercise.slug)
    }

    @Test
    fun `campos desconocidos de la misma version se ignoran`() {
        val text = """{"formatVersion": 2, "routines": [], "history": [], "notes": [],
            "settings": {}, "campoNuevoMinor": [1,2,3]}"""
        assertEquals(2, BackupCodec.decode(text).formatVersion)
    }

    @Test
    fun `version futura se rechaza con mensaje claro aunque el resto del esquema sea distinto`() {
        val text = """{"formatVersion": 3, "algoCompletamenteDistinto": true}"""
        try {
            BackupCodec.decode(text)
            fail("debía rechazar")
        } catch (e: BackupVersionException) {
            assertEquals(3, e.fileVersion)
            assertTrue(e.message!!.contains("versión más nueva de la app"))
        }
    }

    @Test
    fun `json invalido o de forma inesperada se rechaza`() {
        val invalid = listOf(
            "esto no es json",
            "",
            "[1,2,3]",
            "{}",
            """{"routines": [], "history": [], "notes": []}""", // falta settings
            """{"formatVersion": "dos", "routines": [], "history": [], "notes": [], "settings": {}}""",
            """{"formatVersion": 0, "routines": [], "history": [], "notes": [], "settings": {}}""",
            """{"routines": [], "notes": [], "settings": {},
                "history": [{"id":"h","exerciseId":"e","date":"no-es-fecha","type":"EFFECTIVE","reps":1,"weightKg":1.0}]}""",
        )
        invalid.forEach { text ->
            try {
                BackupCodec.decode(text)
                fail("debía rechazar: $text")
            } catch (e: BackupException) {
                assertTrue(e.message.orEmpty().isNotBlank())
            }
        }
    }

    @Test
    fun `valores absurdos se rechazan en la validacion`() {
        val bad = fullData().copy(history = listOf(HistoryPoint("h", "e", day, SetType.EFFECTIVE, -1, 10.0)))
        try {
            BackupCodec.decode(BackupCodec.encode(bad))
            fail("debía rechazar")
        } catch (e: BackupFormatException) {
            assertTrue(e.message!!.startsWith("datos inválidos"))
        }
    }

    @Test
    fun `el tipo cardio de un ejercicio exportado sobrevive`() {
        val data = fullData().copy(
            exercises = listOf(ExportedExercise(Exercise("c", "Cinta", "Cardio", "Máquina", type = ExerciseType.CARDIO))),
        )
        assertEquals(ExerciseType.CARDIO, BackupCodec.decode(BackupCodec.encode(data)).exercises.single().exercise.type)
    }

    @Test
    fun `un respaldo sin cardioGraceSeconds da 5 por defecto`() {
        val v1 = """{"routines": [], "history": [], "notes": [], "settings": {"theme": "DARK"}}"""
        assertEquals(5, BackupCodec.decode(v1).settings.cardioGraceSeconds)
        val v2 = """{"formatVersion": 2, "routines": [], "history": [], "notes": [], "settings": {}}"""
        assertEquals(5, BackupCodec.decode(v2).settings.cardioGraceSeconds)
    }

    @Test
    fun `la gracia del cardio hace ida y vuelta en el respaldo incluido el 0`() {
        listOf(0, 3, 15).forEach { grace ->
            val data = fullData().copy(settings = AppSettings(cardioGraceSeconds = grace))
            val text = BackupCodec.encode(data)
            assertTrue(text.contains("\"cardioGraceSeconds\": $grace"))
            assertEquals(grace, BackupCodec.decode(text).settings.cardioGraceSeconds)
        }
    }

    @Test
    fun `una gracia fuera de 0 a 15 se rechaza`() {
        listOf(-1, 16).forEach { grace ->
            val text = """{"formatVersion": 2, "routines": [], "history": [], "notes": [],
                "settings": {"cardioGraceSeconds": $grace}}"""
            assertTrue(runCatching { BackupCodec.decode(text) }.exceptionOrNull() is BackupFormatException)
        }
    }
}
