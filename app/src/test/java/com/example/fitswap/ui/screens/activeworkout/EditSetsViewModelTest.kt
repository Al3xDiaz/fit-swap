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
import com.example.fitswap.domain.logic.SetEdit
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.Routine
import com.example.fitswap.domain.model.RoutineDay
import com.example.fitswap.domain.model.RoutineExercise
import com.example.fitswap.domain.model.SetType
import com.example.fitswap.domain.model.WarmupStage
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

private const val RID = "rt"
private const val DID = "rt-day"
private const val SLOT_NO_WARMUP = "slot-sin-calentamiento"
private const val SLOT_WARMUP = "slot-con-calentamiento"

class EditSetsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val today = FixedCurrentDateProvider(DayOfWeek.TUESDAY).today()

    private fun slot(id: String, warmups: List<WarmupStage>) = RoutineExercise(
        id = id, exercise = Exercise("ex-$id", "Ejercicio $id", "Pecho", "Mancuernas"),
        approachSets = 0, effectiveSets = 3, effectiveRepsLabel = "6–10", restLabel = "2 min",
        repsMin = 6, repsMax = 10, restSeconds = 120, warmupStages = warmups,
    )

    private class Env(
        val vm: ActiveExerciseViewModel,
        val sets: FakeSetRepository,
        val history: FakeHistoryRepository,
        val rest: FakeRestTimer,
    )

    private fun env(slotId: String): Env {
        val routines = FakeRoutineRepository()
        val day = RoutineDay(
            DID, "Día",
            listOf(
                slot(SLOT_NO_WARMUP, emptyList()),
                slot(SLOT_WARMUP, listOf(WarmupStage(8, 50))),
            ),
            DayOfWeek.TUESDAY,
        )
        kotlinx.coroutines.runBlocking { routines.replaceRoutines(listOf(Routine(RID, "R", listOf(day), true))) }
        val sets = FakeSetRepository()
        val history = FakeHistoryRepository()
        val rest = FakeRestTimer()
        val workout = FakeWorkoutSessionRepository()
        val notes = FakeNotesRepository()
        val cardio = FakeCardioSessionRepository()
        val vm = ActiveExerciseViewModel(
            savedStateHandle = SavedStateHandle(mapOf("routineId" to RID, "dayId" to DID, "exerciseId" to slotId)),
            routineRepository = routines, setRepository = sets, historyRepository = history,
            substituteRepository = FakeSubstituteRepository(), workoutSessionRepository = workout,
            currentDateProvider = FixedCurrentDateProvider(DayOfWeek.TUESDAY),
            settingsRepository = FakeSettingsRepository(), galleryRepository = FakeGalleryRepository(),
            notesRepository = notes, restTimerController = rest, restSession = com.example.fitswap.timer.RestSessionHolder(rest, kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined)), cardioSessionRepository = cardio,
            cardioTimerController = FakeCardioTimer(), progressionRepository = FakeProgressionRepository(),
            routineSessionFinisher = RoutineSessionFinisher(
                setRepository = sets, historyRepository = history, cardioSessionRepository = cardio,
                notesRepository = notes, workoutSessionRepository = workout,
                currentDateProvider = FixedCurrentDateProvider(DayOfWeek.TUESDAY),
            ),
        )
        return Env(vm, sets, history, rest)
    }

    // ---- (A) peso a trabajar ----

    @Test
    fun `sin calentamiento no se pide el peso aunque no haya historial`() = runTest {
        val state = env(SLOT_NO_WARMUP).vm.uiState.first { !it.isLoading }

        assertFalse(state.hasWarmupOrApproach)
        assertFalse(state.needsWeightPrompt)
        assertEquals(SetType.EFFECTIVE, state.currentSet?.type)
        assertTrue(state.currentStageWeightIsEffective)
    }

    @Test
    fun `con calentamiento y sin historial si se pide el peso`() = runTest {
        val state = env(SLOT_WARMUP).vm.uiState.first { !it.isLoading }

        assertTrue(state.hasWarmupOrApproach)
        assertTrue(state.needsWeightPrompt)
    }

    @Test
    fun `sin calentamiento el peso efectivo se edita y se registra en la serie efectiva`() = runTest {
        val e = env(SLOT_NO_WARMUP)
        e.vm.uiState.first { !it.isLoading }

        e.vm.onEffectiveWeightInputChanged("32.5")
        e.vm.registerSet()

        val logged = e.sets.observeLoggedSets(SLOT_NO_WARMUP, today).first().single()
        assertEquals(32.5, logged.weightKg, 0.0)
        assertEquals(SetType.EFFECTIVE, logged.type)
    }

    // ---- (B) editar series registradas ----

    private fun registered(e: Env, count: Int) {
        e.vm.onEffectiveWeightInputChanged("20.0")
        repeat(count) { e.vm.registerSet() }
    }

    @Test
    fun `la lista de series registradas refleja lo registrado hoy`() = runTest {
        val e = env(SLOT_WARMUP)
        e.vm.uiState.first { !it.isLoading }
        assertTrue(e.vm.uiState.value.loggedSets.isEmpty())

        registered(e, 2) // calentamiento + 1 efectiva

        val rows = e.vm.uiState.value.loggedSets
        assertEquals(listOf(SetType.WARMUP, SetType.EFFECTIVE), rows.map { it.type })
        assertEquals(listOf(1, 1), rows.map { it.number })
    }

    @Test
    fun `editar reps y peso actualiza la serie y su historial sin duplicar`() = runTest {
        val e = env(SLOT_NO_WARMUP)
        e.vm.uiState.first { !it.isLoading }
        registered(e, 2)
        val target = e.vm.uiState.value.loggedSets.first()
        val exId = "ex-$SLOT_NO_WARMUP"
        val before = e.history.observeHistoryForDate(exId, today).first()
        assertEquals(2, before.size)

        e.vm.saveEditedSets(listOf(SetEdit(target.id, reps = 12, weightKg = 27.5)))

        val sets = e.sets.observeLoggedSets(SLOT_NO_WARMUP, today).first()
        assertEquals(2, sets.size)
        assertEquals(12, sets.single { it.id == target.id }.reps)
        assertEquals(27.5, sets.single { it.id == target.id }.weightKg, 0.0)
        val points = e.history.observeHistoryForDate(exId, today).first()
        assertEquals(2, points.size)
        val point = points.single { it.id == "$exId-${target.id.substringAfterLast('-')}" }
        assertEquals(12, point.reps)
        assertEquals(27.5, point.weightKg, 0.0)
        assertEquals(12, e.vm.uiState.value.loggedSets.first().reps)
    }

    @Test
    fun `editar no cambia el plan ni reinicia el descanso`() = runTest {
        val e = env(SLOT_NO_WARMUP)
        e.vm.uiState.first { !it.isLoading }
        registered(e, 1) // 1 efectiva (no es la última) -> arranca descanso
        val remainingBefore = e.vm.uiState.value.restRemainingSeconds
        val stageBefore = e.vm.uiState.value.currentSet?.stageNumber
        val target = e.vm.uiState.value.loggedSets.single()

        e.vm.saveEditedSets(listOf(SetEdit(target.id, 9, 25.0)))

        assertEquals(stageBefore, e.vm.uiState.value.currentSet?.stageNumber)
        assertEquals(1, e.vm.uiState.value.effectiveSetsDone)
        assertEquals(remainingBefore, e.vm.uiState.value.restRemainingSeconds)
        assertEquals(1, e.sets.observeLoggedSets(SLOT_NO_WARMUP, today).first().size)
    }

    @Test
    fun `valores invalidos no se guardan`() = runTest {
        val e = env(SLOT_NO_WARMUP)
        e.vm.uiState.first { !it.isLoading }
        registered(e, 2)
        val ids = e.vm.uiState.value.loggedSets.map { it.id }

        e.vm.saveEditedSets(listOf(SetEdit(ids[0], 15, 30.0), SetEdit(ids[1], 0, 30.0)))
        e.vm.saveEditedSets(listOf(SetEdit(ids[0], 5, 1000.0)))
        e.vm.saveEditedSets(listOf(SetEdit(ids[0], 5, -2.0)))

        val sets = e.sets.observeLoggedSets(SLOT_NO_WARMUP, today).first()
        assertTrue(sets.all { it.weightKg == 20.0 })
    }

    @Test
    fun `editar reps efectivas actualiza la sugerencia de progresion`() = runTest {
        val e = env(SLOT_NO_WARMUP) // 3 efectivas, tope del rango = 10
        e.vm.uiState.first { !it.isLoading }
        registered(e, 3)
        assertNull(e.vm.uiState.value.suggestedDecision)

        e.vm.saveEditedSets(e.vm.uiState.value.loggedSets.map { SetEdit(it.id, 10, 20.0) })

        assertEquals(com.example.fitswap.domain.model.ProgressionDecision.UP, e.vm.uiState.value.suggestedDecision)
    }
}
