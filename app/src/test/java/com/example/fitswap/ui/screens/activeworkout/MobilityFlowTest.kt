@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.fitswap.ui.screens.activeworkout

import androidx.lifecycle.SavedStateHandle
import com.example.fitswap.MainDispatcherRule
import com.example.fitswap.data.repository.fake.FakeCardioSessionRepository
import com.example.fitswap.data.repository.fake.FakeGalleryRepository
import com.example.fitswap.data.repository.fake.FakeHistoryRepository
import com.example.fitswap.data.repository.fake.FakeNotesRepository
import com.example.fitswap.data.repository.fake.FakeProgressionRepository
import com.example.fitswap.data.repository.fake.FakeRoutineRepository
import com.example.fitswap.data.repository.fake.FakeSetRepository
import com.example.fitswap.data.repository.fake.FakeSettingsRepository
import com.example.fitswap.data.repository.fake.FakeSubstituteRepository
import com.example.fitswap.data.repository.fake.FakeWorkoutSessionRepository
import com.example.fitswap.data.session.RoutineSessionFinisher
import com.example.fitswap.data.time.FixedCurrentDateProvider
import com.example.fitswap.domain.model.CardioPhase
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.ExerciseMechanics
import com.example.fitswap.domain.model.ExerciseType
import com.example.fitswap.domain.model.ProgressionDecision
import com.example.fitswap.domain.model.Routine
import com.example.fitswap.domain.model.RoutineDay
import com.example.fitswap.domain.model.RoutineExercise
import com.example.fitswap.timer.FakeCardioTimer
import com.example.fitswap.timer.FakeRestTimer
import java.time.DayOfWeek
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val ROUTINE = "r"
private const val DAY = "r-day"

private fun mobility(slug: String, dose: String) = RoutineExercise(
    id = "$DAY-$slug",
    exercise = Exercise(slug, "Mov $slug", "Movilidad", "Peso corporal", type = ExerciseType.MOBILITY, slug = slug, notes = "n"),
    approachSets = 0, effectiveSets = 1, effectiveRepsLabel = dose, restLabel = "—",
)

private fun strength(slug: String, mechanics: ExerciseMechanics?) = RoutineExercise(
    id = "$DAY-$slug",
    exercise = Exercise(slug, "Fuerza $slug", "Pecho", "Barra", slug = slug, mechanics = mechanics),
    approachSets = 0, effectiveSets = 2, effectiveRepsLabel = "8–10", restLabel = "2 min",
    repsMin = 8, repsMax = 10, restSeconds = 120,
)

private fun cardio(position: String) = RoutineExercise(
    id = "$DAY-cardio-$position",
    exercise = Exercise("c-$position", "Cardio $position", "Cardio", "Remo", type = ExerciseType.CARDIO, slug = "c-$position"),
    approachSets = 0, effectiveSets = 1, effectiveRepsLabel = "5 min", restLabel = "—",
    cardioPhases = listOf(CardioPhase("warmup", 5, 3)),
)

private val CARDIO_START = cardio("start")
private val M1 = mobility("m1", "6-8 por pierna")
private val M2 = mobility("m2", "10")
private val M3 = mobility("m3", "2x10 con pausa de 2 s")
private val S_ISO = strength("iso", ExerciseMechanics.ISOLATION)
private val S_COMP = strength("comp", ExerciseMechanics.COMPOUND)
private val S_UNKNOWN = strength("unknown", null)
private val CARDIO_END = cardio("end")

class MobilityFlowTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val today = FixedCurrentDateProvider(DayOfWeek.TUESDAY)

    private class Harness(
        val vm: ActiveExerciseViewModel,
        val restTimer: FakeRestTimer,
        val setRepository: FakeSetRepository,
        val historyRepository: FakeHistoryRepository,
        val cardioRepository: FakeCardioSessionRepository,
        val progression: FakeProgressionRepository,
    )

    private fun harness(active: RoutineExercise, exercises: List<RoutineExercise>): Harness {
        val routines = FakeRoutineRepository()
        val restTimer = FakeRestTimer()
        val sets = FakeSetRepository()
        val history = FakeHistoryRepository()
        val cardioRepo = FakeCardioSessionRepository()
        val progression = FakeProgressionRepository()
        val session = FakeWorkoutSessionRepository()
        val notes = FakeNotesRepository()
        kotlinx.coroutines.runBlocking {
            routines.replaceRoutines(listOf(Routine(ROUTINE, "R", listOf(RoutineDay(DAY, "Día", exercises)), isDefault = true)))
        }
        val vm = ActiveExerciseViewModel(
            savedStateHandle = SavedStateHandle(mapOf("routineId" to ROUTINE, "dayId" to DAY, "exerciseId" to active.id)),
            routineRepository = routines,
            setRepository = sets,
            historyRepository = history,
            substituteRepository = FakeSubstituteRepository(),
            workoutSessionRepository = session,
            currentDateProvider = today,
            settingsRepository = FakeSettingsRepository(),
            galleryRepository = FakeGalleryRepository(),
            notesRepository = notes,
            restTimerController = restTimer,
            restSession = com.example.fitswap.timer.RestSessionHolder(restTimer, kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined)),
            cardioSessionRepository = cardioRepo,
            cardioTimerController = FakeCardioTimer(),
            progressionRepository = progression,
            routineSessionFinisher = RoutineSessionFinisher(sets, history, cardioRepo, notes, session, today),
        )
        return Harness(vm, restTimer, sets, history, cardioRepo, progression)
    }

    private val day = listOf(CARDIO_START, M1, M2, M3, S_ISO, S_COMP, S_UNKNOWN, CARDIO_END)

    @Test
    fun `el bloque de movilidad expone todos sus movimientos como un solo paso sin pedir peso ni series`() = runTest {
        val h = harness(M1, day)

        val state = h.vm.uiState.first { !it.isLoading }

        assertEquals(ExerciseType.MOBILITY, state.exerciseType)
        assertEquals(listOf(M1.id, M2.id, M3.id), state.mobilityMovements.map { it.routineExerciseId })
        assertEquals(listOf("6-8 por pierna", "10", "2x10 con pausa de 2 s"), state.mobilityMovements.map { it.dose })
        assertEquals(0, state.mobilityIndex)
        assertEquals(M1.exercise, state.exercise)
        assertEquals("6-8 por pierna", state.plannedExercise?.effectiveRepsLabel)
        // El bloque entero es un paso: anterior = cardio, siguiente = primer ejercicio de fuerza.
        assertEquals(CARDIO_START.id, state.previousExerciseId)
        assertEquals(S_ISO.id, state.nextExerciseId)
        assertFalse(state.needsWeightPrompt)
        assertNull(state.currentSet)
        assertEquals(0, state.effectiveSetsTotal)
        assertTrue(state.phases.isEmpty())
    }

    @Test
    fun `abrir cualquier slot del bloque da el mismo bloque y navegacion`() = runTest {
        listOf(M1, M2, M3).forEachIndexed { i, active ->
            val state = harness(active, day).vm.uiState.first { !it.isLoading }
            assertEquals(3, state.mobilityMovements.size)
            assertEquals(i, state.mobilityIndex)
            assertEquals(active.exercise, state.exercise)
            assertEquals(CARDIO_START.id, state.previousExerciseId)
            assertEquals(S_ISO.id, state.nextExerciseId)
        }
    }

    @Test
    fun `las flechas cambian de movimiento y el ejercicio mostrado, sin salir de los extremos`() = runTest {
        val h = harness(M1, day)
        h.vm.uiState.first { !it.isLoading }

        h.vm.selectMobilityMovement(1)
        assertEquals(1, h.vm.uiState.value.mobilityIndex)
        assertEquals(M2.exercise, h.vm.uiState.value.exercise)
        assertEquals("10", h.vm.uiState.value.plannedExercise?.effectiveRepsLabel)

        h.vm.selectMobilityMovement(2)
        assertEquals(M3.exercise, h.vm.uiState.value.exercise)

        h.vm.selectMobilityMovement(3)
        h.vm.selectMobilityMovement(-1)
        assertEquals(2, h.vm.uiState.value.mobilityIndex)
        assertNull(h.vm.uiState.value.autoAdvanceToExerciseId)
    }

    @Test
    fun `Hecho desde cualquier movimiento pasa al primer ejercicio de fuerza sin descanso ni registros`() = runTest {
        listOf(M1, M2, M3).forEach { active ->
            val h = harness(active, day)
            h.vm.uiState.first { !it.isLoading }

            h.vm.completeMobility()

            val state = h.vm.uiState.first()
            assertEquals(S_ISO.id, state.autoAdvanceToExerciseId)
            assertFalse(state.betweenExercisesRestActive)
            assertNull(h.restTimer.lastStartedSeconds)
            assertNull(state.restRemainingSeconds)
            listOf(M1, M2, M3, S_ISO).forEach { re ->
                assertTrue(h.setRepository.observeLoggedSets(re.id, today.today()).first().isEmpty())
                assertTrue(h.historyRepository.observeHistory(re.exercise.id).first().isEmpty())
                assertTrue(h.cardioRepository.observeSessions(re.exercise.id).first().isEmpty())
                assertNull(h.progression.lastDecision(re.exercise.id))
            }
        }
    }

    @Test
    fun `si el bloque de movilidad es lo ultimo del dia Hecho no avanza a ninguna parte`() = runTest {
        val h = harness(M2, listOf(CARDIO_START, M1, M2))
        val state = h.vm.uiState.first { !it.isLoading }
        assertNull(state.nextExerciseId)
        assertEquals(2, state.mobilityMovements.size)

        h.vm.completeMobility()

        assertNull(h.vm.uiState.first().autoAdvanceToExerciseId)
    }

    @Test
    fun `completar o elegir movimiento fuera de movilidad no hace nada`() = runTest {
        val h = harness(S_ISO, day)
        h.vm.uiState.first { !it.isLoading }

        h.vm.completeMobility()
        h.vm.selectMobilityMovement(1)

        val state = h.vm.uiState.first()
        assertNull(state.autoAdvanceToExerciseId)
        assertTrue(state.mobilityMovements.isEmpty())
    }

    @Test
    fun `tras la fuerza el descanso entre ejercicios sigue disparandose y el orden previo no cambia`() = runTest {
        val h = harness(S_ISO, day)
        h.vm.uiState.first { !it.isLoading }
        // Anterior desde la fuerza vuelve al inicio del bloque de movilidad (un solo paso).
        assertEquals(M1.id, h.vm.uiState.value.previousExerciseId)
        assertEquals(S_COMP.id, h.vm.uiState.value.nextExerciseId)
        repeat(2) { h.vm.registerSet() }

        h.vm.chooseProgression(ProgressionDecision.SAME)

        assertTrue(h.restTimer.lastStartedBetweenExercises)
        assertTrue(h.vm.uiState.first().betweenExercisesRestActive)
    }

    @Test
    fun `el descanso entre ejercicios depende de la mecanica del ejercicio terminado`() = runTest {
        suspend fun restAfter(active: RoutineExercise): Int? {
            val h = harness(active, day)
            h.vm.uiState.first { !it.isLoading }
            repeat(2) { h.vm.registerSet() }
            h.vm.chooseProgression(ProgressionDecision.SAME)
            return h.restTimer.lastStartedSeconds
        }
        assertEquals(120, restAfter(S_ISO))
        assertEquals(180, restAfter(S_COMP))
        assertEquals(180, restAfter(S_UNKNOWN))
    }

    private val sinDescanso = RoutineExercise(
        id = "$DAY-sin-descanso",
        exercise = Exercise("sd", "Fuerza sin descanso", "Pecho", "Barra", slug = "sd"),
        approachSets = 0, effectiveSets = 2, effectiveRepsLabel = "8–10", restLabel = "—",
        repsMin = 8, repsMax = 10,
    )

    @Test
    fun `boton rapido de descanso en un ejercicio sin descanso definido muestra el contador`() = runTest {
        val h = harness(sinDescanso, listOf(sinDescanso))
        h.vm.uiState.first { !it.isLoading }
        assertNull(h.vm.uiState.value.restRemainingSeconds)

        h.vm.addRestSeconds(30)

        assertEquals(30, h.restTimer.lastStartedSeconds)
        val state = h.vm.uiState.first { it.restRemainingSeconds != null }
        assertEquals(30, state.restRemainingSeconds)
        assertEquals(30, state.restTotalSeconds)
        assertFalse(state.betweenExercisesRestActive)

        h.vm.addRestSeconds(30)
        assertEquals(60, h.vm.uiState.value.restRemainingSeconds)
        h.vm.skipRest()
        assertNull(h.vm.uiState.value.restRemainingSeconds)
    }

    @Test
    fun `boton rapido de descanso tambien publica el contador en cardio y en movilidad`() = runTest {
        for (active in listOf(CARDIO_START, M1)) {
            val h = harness(active, day)
            h.vm.uiState.first { !it.isLoading }

            h.vm.addRestSeconds(30)

            assertEquals(30, h.vm.uiState.value.restRemainingSeconds)
            h.vm.skipRest()
            assertNull(h.vm.uiState.value.restRemainingSeconds)
        }
    }
}
