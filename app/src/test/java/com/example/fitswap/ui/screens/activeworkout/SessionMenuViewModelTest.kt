package com.example.fitswap.ui.screens.activeworkout

import androidx.lifecycle.SavedStateHandle
import com.example.fitswap.MainDispatcherRule
import com.example.fitswap.data.repository.fake.ExerciseCatalog
import com.example.fitswap.data.repository.fake.FakeRoutineRepository
import com.example.fitswap.data.repository.fake.FakeSetRepository
import com.example.fitswap.data.repository.fake.FakeCardioSessionRepository
import com.example.fitswap.data.repository.fake.FakeHistoryRepository
import com.example.fitswap.data.repository.fake.FakeNotesRepository
import com.example.fitswap.data.repository.fake.FakeWorkoutSessionRepository
import com.example.fitswap.data.session.RoutineSessionFinisher
import com.example.fitswap.data.time.CurrentDateProvider
import com.example.fitswap.data.time.FixedCurrentDateProvider
import com.example.fitswap.domain.model.CardioPhase
import com.example.fitswap.domain.model.CardioSession
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.ExerciseType
import com.example.fitswap.domain.model.LoggedSet
import com.example.fitswap.domain.model.Routine
import com.example.fitswap.domain.model.RoutineDay
import com.example.fitswap.domain.model.RoutineExercise
import com.example.fitswap.domain.model.SetType
import java.time.DayOfWeek
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val ROUTINE_ID = "default"
private const val PUSH_DAY_ID = "default-martes"

// Orden del día (Martes — Push): calentamiento (cardio), elevaciones, press militar, press de
// pecho, aperturas, fondos, extensión cuerda, extensión overhead, vuelta a la calma (cardio).
private const val ELEVACIONES_ID = "default-martes-elevaciones-laterales" // approach=0, effective=4
private const val PRESS_MILITAR_ID = "default-martes-press-militar-maquina" // approach=1, effective=4

class SessionMenuViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun viewModel(
        activeExerciseId: String,
        setRepository: FakeSetRepository = FakeSetRepository(),
        workoutSessionRepository: FakeWorkoutSessionRepository = FakeWorkoutSessionRepository(),
        currentDateProvider: CurrentDateProvider = FixedCurrentDateProvider(DayOfWeek.TUESDAY),
        routineRepository: FakeRoutineRepository = FakeRoutineRepository(),
        cardioSessionRepository: FakeCardioSessionRepository = FakeCardioSessionRepository(),
        dayId: String = PUSH_DAY_ID,
        routineId: String = ROUTINE_ID,
    ) = SessionMenuViewModel(
        savedStateHandle = SavedStateHandle(
            mapOf("routineId" to routineId, "dayId" to dayId, "exerciseId" to activeExerciseId)
        ),
        routineRepository = routineRepository,
        setRepository = setRepository,
        cardioSessionRepository = cardioSessionRepository,
        workoutSessionRepository = workoutSessionRepository,
        currentDateProvider = currentDateProvider,
        routineSessionFinisher = RoutineSessionFinisher(
            setRepository = setRepository,
            historyRepository = FakeHistoryRepository(),
            cardioSessionRepository = cardioSessionRepository,
            notesRepository = FakeNotesRepository(),
            workoutSessionRepository = workoutSessionRepository,
            currentDateProvider = currentDateProvider,
        ),
    )

    @Test
    fun `el ejercicio activo se marca ACTIVE y el resto sin registros PENDING`() = runTest {
        val viewModel = viewModel(activeExerciseId = ELEVACIONES_ID)

        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(9, state.items.size) // 7 de fuerza + calentamiento y vuelta a la calma (cardio)
        val elevaciones = state.items.first { it.routineExerciseId == ELEVACIONES_ID }
        val pressMilitar = state.items.first { it.routineExerciseId == PRESS_MILITAR_ID }
        assertEquals(SessionExerciseStatus.ACTIVE, elevaciones.status)
        assertEquals(SessionExerciseStatus.PENDING, pressMilitar.status)
    }

    @Test
    fun `un ejercicio con todas sus series registradas se marca DONE`() = runTest {
        val setRepository = FakeSetRepository()
        val today = FixedCurrentDateProvider(DayOfWeek.TUESDAY).today()
        // Elevaciones laterales: 1 warmup + 4 effective = 5 series para completarlo.
        repeat(5) { index ->
            setRepository.logSet(
                LoggedSet(id = "log-$index", routineExerciseId = ELEVACIONES_ID, type = SetType.EFFECTIVE, reps = 10, weightKg = 1.0, date = today)
            )
        }

        val viewModel = viewModel(activeExerciseId = PRESS_MILITAR_ID, setRepository = setRepository)

        val state = viewModel.uiState.first { !it.isLoading }

        val elevaciones = state.items.first { it.routineExerciseId == ELEVACIONES_ID }
        assertEquals(SessionExerciseStatus.DONE, elevaciones.status)
    }

    @Test
    fun `el nombre mostrado usa el sustituto si hubo swap en ese slot`() = runTest {
        val sessionRepository = FakeWorkoutSessionRepository()
        sessionRepository.substituteExercise(PRESS_MILITAR_ID, ExerciseCatalog.pressDeHombroEnMaquina)

        val viewModel = viewModel(activeExerciseId = ELEVACIONES_ID, workoutSessionRepository = sessionRepository)

        val state = viewModel.uiState.first { !it.isLoading }

        val pressMilitar = state.items.first { it.routineExerciseId == PRESS_MILITAR_ID }
        assertEquals("Press de hombro en máquina", pressMilitar.exerciseName)
    }

    @Test
    fun `guardar rutina limpia las sustituciones de la sesion`() = runTest {
        val sessionRepository = FakeWorkoutSessionRepository()
        sessionRepository.substituteExercise(PRESS_MILITAR_ID, ExerciseCatalog.pressDeHombroEnMaquina)
        val viewModel = viewModel(activeExerciseId = ELEVACIONES_ID, workoutSessionRepository = sessionRepository)
        viewModel.uiState.first { !it.isLoading }

        viewModel.saveRoutine()

        val substitution = sessionRepository.observeSubstitution(PRESS_MILITAR_ID).first()
        assertNull(substitution)
    }

    @Test
    fun `descartar rutina limpia las sustituciones y borra las series de hoy`() = runTest {
        val setRepository = FakeSetRepository()
        val today = FixedCurrentDateProvider(DayOfWeek.TUESDAY).today()
        setRepository.logSet(
            LoggedSet(id = "log-0", routineExerciseId = PRESS_MILITAR_ID, type = SetType.EFFECTIVE, reps = 10, weightKg = 1.0, date = today)
        )
        val sessionRepository = FakeWorkoutSessionRepository()
        sessionRepository.substituteExercise(PRESS_MILITAR_ID, ExerciseCatalog.pressDeHombroEnMaquina)
        val viewModel = viewModel(
            activeExerciseId = ELEVACIONES_ID,
            setRepository = setRepository,
            workoutSessionRepository = sessionRepository,
        )
        viewModel.uiState.first { !it.isLoading }

        viewModel.discardRoutine()

        assertNull(sessionRepository.observeSubstitution(PRESS_MILITAR_ID).first())
        assertTrue(setRepository.observeLoggedSets(PRESS_MILITAR_ID, today).first().isEmpty())
    }

    private fun mobilityItem(slug: String) = RoutineExercise(
        id = "d-$slug",
        exercise = Exercise(slug, "Mov $slug", "Movilidad", "Peso corporal", type = ExerciseType.MOBILITY, slug = slug),
        approachSets = 0, effectiveSets = 1, effectiveRepsLabel = "10", restLabel = "—",
    )

    private val cardioStart = RoutineExercise(
        id = "d-cardio-start",
        exercise = Exercise("c-start", "Calentamiento general", "Cardio", "Máquina de cardio", type = ExerciseType.CARDIO),
        approachSets = 0, effectiveSets = 1, effectiveRepsLabel = "5 min", restLabel = "—",
        cardioPhases = listOf(CardioPhase("warmup", 5, 3)),
    )

    private val strengthItem = RoutineExercise(
        id = "d-press",
        exercise = Exercise("press", "Press", "Pecho", "Barra", slug = "press"),
        approachSets = 0, effectiveSets = 2, effectiveRepsLabel = "8–10", restLabel = "2 min",
        repsMin = 8, repsMax = 10, restSeconds = 120,
    )

    private fun mobilityRoutines() = FakeRoutineRepository().also { repo ->
        kotlinx.coroutines.runBlocking {
            repo.replaceRoutines(
                listOf(
                    Routine(
                        "r", "R",
                        listOf(RoutineDay("d", "Empuje", listOf(cardioStart, mobilityItem("m1"), mobilityItem("m2"), strengthItem))),
                        isDefault = true,
                    ),
                ),
            )
        }
    }

    @Test
    fun `los slots de movilidad consecutivos son una sola entrada Movilidad con su cantidad`() = runTest {
        val viewModel = viewModel(
            activeExerciseId = "d-m2", routineRepository = mobilityRoutines(), dayId = "d", routineId = "r",
        )

        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(listOf("d-cardio-start", "d-m1", "d-press"), state.items.map { it.routineExerciseId })
        assertEquals(listOf(false, true, false), state.items.map { it.isMobility })
        assertEquals(listOf("Calentamiento general", "Movilidad", "Press"), state.items.map { it.exerciseName })
        assertEquals(2, state.items[1].movementCount)
        // Activo estando en cualquier slot del bloque; el cardio sin sesión, pendiente.
        assertEquals(
            listOf(SessionExerciseStatus.PENDING, SessionExerciseStatus.ACTIVE, SessionExerciseStatus.PENDING),
            state.items.map { it.status },
        )
    }

    @Test
    fun `la entrada Movilidad esta pendiente antes del bloque y hecha despues`() = runTest {
        val antes = viewModel(
            activeExerciseId = "d-cardio-start", routineRepository = mobilityRoutines(), dayId = "d", routineId = "r",
        ).uiState.first { !it.isLoading }
        assertEquals(SessionExerciseStatus.PENDING, antes.items.first { it.isMobility }.status)

        val despues = viewModel(
            activeExerciseId = "d-press", routineRepository = mobilityRoutines(), dayId = "d", routineId = "r",
        ).uiState.first { !it.isLoading }
        assertEquals(SessionExerciseStatus.DONE, despues.items.first { it.isMobility }.status)
    }

    @Test
    fun `la movilidad no cuenta como hecha por series registradas y no necesita plan de series`() = runTest {
        // Aunque hubiera "series" con el id del slot de movilidad, el estado depende solo de la posición.
        val setRepository = FakeSetRepository()
        val today = FixedCurrentDateProvider(DayOfWeek.TUESDAY).today()
        setRepository.logSet(LoggedSet("l", "d-m1", SetType.EFFECTIVE, 1, 1.0, today))
        val viewModel = viewModel(
            activeExerciseId = "d-cardio-start", setRepository = setRepository,
            routineRepository = mobilityRoutines(), dayId = "d", routineId = "r",
        )

        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(SessionExerciseStatus.PENDING, state.items.first { it.isMobility }.status)
    }

    @Test
    fun `el cardio se marca DONE por su sesion de hoy y no por series planificadas`() = runTest {
        val cardioRepo = FakeCardioSessionRepository()
        val today = FixedCurrentDateProvider(DayOfWeek.TUESDAY).today()
        val pendiente = viewModel(
            activeExerciseId = "d-press", routineRepository = mobilityRoutines(), dayId = "d", routineId = "r",
            cardioSessionRepository = cardioRepo,
        ).uiState.first { !it.isLoading }
        assertEquals(SessionExerciseStatus.PENDING, pendiente.items.first { it.routineExerciseId == "d-cardio-start" }.status)

        cardioRepo.addSession(CardioSession("s1", "c-start", today, 300, null, null, null))
        val hecho = viewModel(
            activeExerciseId = "d-press", routineRepository = mobilityRoutines(), dayId = "d", routineId = "r",
            cardioSessionRepository = cardioRepo,
        ).uiState.first { !it.isLoading }
        assertEquals(SessionExerciseStatus.DONE, hecho.items.first { it.routineExerciseId == "d-cardio-start" }.status)
    }
}
