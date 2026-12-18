package com.example.fitswap.ui.screens.activeworkout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fitswap.data.repository.CardioSessionRepository
import com.example.fitswap.data.repository.GalleryRepository
import com.example.fitswap.data.repository.HistoryRepository
import com.example.fitswap.data.repository.NotesRepository
import com.example.fitswap.data.repository.ProgressionRepository
import com.example.fitswap.domain.model.ProgressionDecision
import com.example.fitswap.data.repository.RoutineRepository
import com.example.fitswap.data.repository.SetRepository
import com.example.fitswap.data.repository.SettingsRepository
import com.example.fitswap.data.repository.SubstituteRepository
import com.example.fitswap.data.repository.WorkoutSessionRepository
import com.example.fitswap.data.session.RoutineSessionFinisher
import com.example.fitswap.data.time.CurrentDateProvider
import com.example.fitswap.domain.logic.BetweenExercisesRest
import com.example.fitswap.domain.logic.CardioPhaseDisplay
import com.example.fitswap.domain.logic.CardioPhaseDisplays
import com.example.fitswap.domain.logic.CardioPhasePlanner
import com.example.fitswap.domain.logic.CardioPhaseStatus
import com.example.fitswap.domain.model.CardioPhase
import com.example.fitswap.domain.logic.EditableSet
import com.example.fitswap.domain.logic.ExerciseHistoryAnalytics
import com.example.fitswap.domain.logic.LoggedSetEditing
import com.example.fitswap.domain.logic.SetEdit
import com.example.fitswap.domain.logic.HistorySession
import com.example.fitswap.domain.logic.SetPlanner
import com.example.fitswap.domain.logic.SuggestedReps
import com.example.fitswap.domain.model.CardioSession
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.ExerciseType
import com.example.fitswap.domain.model.GalleryItem
import com.example.fitswap.domain.model.HistoryPoint
import com.example.fitswap.domain.model.LoggedSet
import com.example.fitswap.domain.model.PlannedSet
import com.example.fitswap.domain.model.RoutineExercise
import com.example.fitswap.domain.model.SetType
import com.example.fitswap.timer.CardioTimer
import com.example.fitswap.timer.CardioTimerStatus
import com.example.fitswap.timer.RestKind
import com.example.fitswap.timer.RestSessionHolder
import com.example.fitswap.timer.RestTimer
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExerciseHistorySummary(
    val exerciseId: String,
    val exerciseName: String,
    val maxWeightKg: Double?,
    val totalVolumeKg: Double,
    val recentSessions: List<HistorySession>,
    val notesByDate: Map<LocalDate, String> = emptyMap(),
)

/** Estado del timer/formulario de cardio — solo relevante cuando [ActiveExerciseUiState.exerciseType]
 * es [ExerciseType.CARDIO] (ver `CardioTab`). Distancia/ritmo cardíaco/calorías son de entrada
 * manual; la duración la da el propio timer. */
data class CardioUiState(
    val timerState: CardioTimerStatus = CardioTimerStatus.STOPPED,
    val elapsedSeconds: Int = 0,
    val distanceKmInput: String = "",
    val avgHeartRateInput: String = "",
    val caloriesInput: String = "",
    /** Fase actual, lo que queda de ella y la siguiente; nulo sin fases o con el bloque ya terminado. */
    val phaseStatus: CardioPhaseStatus? = null,
    /** El ejercicio tiene fases y ya transcurrieron todas. */
    val blockFinished: Boolean = false,
    /** Duración total del bloque con fases (para mostrar cuenta regresiva); nulo en cardio libre. */
    val totalSeconds: Int? = null,
    /** Presentación por fase (cuenta regresiva de la fase, barra, color); nulo en cardio libre. */
    val display: CardioPhaseDisplay? = null,
    /** Segundos que faltan de la cuenta atrás de gracia (5..1); 0 fuera de [CardioTimerStatus.GRACE]. */
    val graceSecondsRemaining: Int = 0,
) {
    /** Se puede registrar la sesión una vez que el timer no está corriendo y ya transcurrió algo
     * de tiempo — mientras está pausado también se puede, sin necesidad de detenerlo antes. */
    val canComplete: Boolean get() = timerState != CardioTimerStatus.RUNNING && elapsedSeconds > 0
}

data class ActiveExerciseUiState(
    val isLoading: Boolean = true,
    val exercise: Exercise? = null,
    val exerciseType: ExerciseType = ExerciseType.STRENGTH,
    val cardioUiState: CardioUiState? = null,
    val cardioSessions: List<CardioSession> = emptyList(),
    val phases: List<PhaseStatus> = emptyList(),
    val effectiveWeightKg: Double = 1.0,
    /** Texto tal cual lo tipea el usuario en el campo de peso efectivo — puede estar vacío
     * mientras edita; [effectiveWeightKg] es el último valor válido comprometido. */
    val effectiveWeightInput: String = "1.0",
    val lastLoggedWeightKg: Double? = null,
    val currentSet: PlannedSet? = null,
    val currentStageWeightKg: Double = 1.0,
    /** Texto tal cual lo tipea el usuario en el campo de peso de la etapa actual — mismo
     * criterio que [effectiveWeightInput]. */
    val currentStageWeightInput: String = "1.0",
    val currentStageWeightIsEffective: Boolean = false,
    val currentReps: Int = 0,
    /** Texto tal cual lo tipea el usuario en el campo de reps — mismo criterio que
     * [effectiveWeightInput]. */
    val currentRepsInput: String = "0",
    val effectiveSetsDone: Int = 0,
    val effectiveSetsTotal: Int = 0,
    val restRemainingSeconds: Int? = null,
    val restTotalSeconds: Int = 0,
    val isComplete: Boolean = false,
    /** Hay al menos una serie registrada hoy para este ejercicio (completo o a medias) — solo
     * tiene sentido para [ExerciseType.STRENGTH]. Habilita el botón "Descartar datos de hoy"
     * (ver [discardExerciseData]). */
    val hasLoggedDataToday: Boolean = false,
    /** Cuenta regresiva (3, 2, 1) que arranca sola al completar la última serie planificada;
     * al llegar a 0 (o si se toca antes el botón "Completar ejercicio") se guardan en bloque
     * todas las series de la sesión — hasta entonces no se persistió nada (ver [registerSet]). */
    val completionCountdownSeconds: Int? = null,
    /** Id del ejercicio al que hay que avanzar automáticamente apenas termina de guardarse la
     * sesión completa — la pantalla lo consume una sola vez y navega (ver [consumeAutoAdvance]). */
    val autoAdvanceToExerciseId: String? = null,
    /** Ids del ejercicio anterior/siguiente del día para los botones de navegación manual — el
     * timer ya no avanza de ejercicio solo (ver [startRestTimer]). */
    val previousExerciseId: String? = null,
    val nextExerciseId: String? = null,
    val galleryItems: List<GalleryItem> = emptyList(),
    val historySummaries: List<ExerciseHistorySummary> = emptyList(),
    /** Esquema del ejercicio dentro de la rutina (rango de reps, RIR, descanso, calentamiento…). */
    val plannedExercise: RoutineExercise? = null,
    /** Series efectivas de la sesión anterior más reciente (antes de hoy), en orden de registro;
     * alimenta la línea "Anterior → Hoy" y la sugerencia de doble progresión. */
    val previousSession: PreviousSession? = null,
    /** Ejercicio de fuerza sin historial propio ni de sustitutos: hay que pedir el peso de trabajo
     * en vez de asumir 1 kg en silencio. */
    val needsWeightPrompt: Boolean = false,
    /** Peso con el que se abre el sheet cuando la última sesión pidió subir (último peso + paso). */
    val weightPromptSuggestionKg: Double? = null,
    /** El plan tiene al menos una serie de calentamiento o aproximación. Sin ellas el peso de
     * trabajo no se usa como base de cálculo: el modal de peso nunca se abre y el botón rápido
     * "Peso" queda deshabilitado (el peso se escribe en la serie efectiva). */
    val hasWarmupOrApproach: Boolean = true,
    /** Series registradas hoy de este ejercicio, en orden de registro (modal "Editar series"). */
    val loggedSets: List<EditableSet> = emptyList(),
    /** Decisión de progresión tomada hoy al terminar el ejercicio (nula hasta que se elige). */
    val progressionDecision: ProgressionDecision? = null,
    /** Lo que sugiere la doble progresión: subir si todas las series efectivas de hoy llegaron al
     * tope del rango de reps. Solo es una pista visual; la decisión es del usuario. */
    val suggestedDecision: ProgressionDecision? = null,
    /** Hay un descanso entre ejercicios propuesto (ya se eligió qué hacer con el peso y existe un
     * ejercicio siguiente); la cuenta regresiva sale de [restRemainingSeconds]. No avanza solo. */
    val betweenExercisesRestActive: Boolean = false,
    /** El descanso entre ejercicios llegó a 0: se resalta "Siguiente ejercicio". */
    val betweenExercisesRestFinished: Boolean = false,
    /** Solo para [ExerciseType.MOBILITY]: los movimientos del bloque de movilidad del día (slots
     * MOBILITY consecutivos) — la sesión los trata como un único paso. */
    val mobilityMovements: List<MobilityMovement> = emptyList(),
    /** Movimiento mostrado del bloque (estado de UI, no persistido). */
    val mobilityIndex: Int = 0,
)

/** Un movimiento del bloque de movilidad: su slot en la rutina, el ejercicio y la dosis (texto). */
data class MobilityMovement(val routineExerciseId: String, val exercise: Exercise, val dose: String)

/** Series efectivas de la última sesión previa a hoy de un ejercicio. */
data class PreviousSession(val date: java.time.LocalDate, val sets: List<HistoryPoint>) {
    val topWeightKg: Double get() = sets.maxOf { it.weightKg }
    /** Todas las series de la sesión llegaron al tope del rango → toca subir peso (doble progresión). */
    fun reachedTopOfRange(repsMax: Int?): Boolean =
        repsMax != null && sets.isNotEmpty() && sets.all { it.reps >= repsMax && it.weightKg >= topWeightKg }
}

private const val COMPLETION_COUNTDOWN_SECONDS = 3

data class PhaseStatus(val type: SetType, val state: PhaseState)

enum class PhaseState { DONE, ACTIVE, PENDING }

@HiltViewModel
class ActiveExerciseViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val routineRepository: RoutineRepository,
    private val setRepository: SetRepository,
    private val historyRepository: HistoryRepository,
    private val substituteRepository: SubstituteRepository,
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val currentDateProvider: CurrentDateProvider,
    private val settingsRepository: SettingsRepository,
    private val galleryRepository: GalleryRepository,
    private val notesRepository: NotesRepository,
    private val restTimerController: RestTimer,
    private val restSession: RestSessionHolder,
    private val cardioSessionRepository: CardioSessionRepository,
    private val cardioTimerController: CardioTimer,
    private val progressionRepository: ProgressionRepository,
    private val routineSessionFinisher: RoutineSessionFinisher,
) : ViewModel() {

    private val routineId: String = checkNotNull(savedStateHandle["routineId"])
    private val dayId: String = checkNotNull(savedStateHandle["dayId"])
    private val exerciseId: String = checkNotNull(savedStateHandle["exerciseId"])

    private val _uiState = MutableStateFlow(ActiveExerciseUiState())
    val uiState: StateFlow<ActiveExerciseUiState> = _uiState.asStateFlow()

    private var routineExercise: RoutineExercise? = null
    private var plan: List<PlannedSet> = emptyList()
    private var planIndex = 0
    private var loggedSetSeq = 0
    private var effectiveWeightKg = 1.0

    /** El usuario ya fijó, editó u omitió el peso en esta pantalla: no se vuelve a pedir ni se
     * pisa al cambiar de ejercicio por una alternativa. */
    private var weightTouched = false

    /** Reps de las series efectivas registradas en esta pantalla (para sugerir la progresión). */
    private val todayEffectiveReps = mutableListOf<Int>()
    private var manualStageWeightOverrideKg: Double? = null
    private var substitutedExercise: Exercise? = null
    private var historyJob: Job? = null

    /** Reps de la última efectiva de hoy / del día previo más reciente del ejercicio mostrado
     * (ver [SuggestedReps]); se cargan antes del primer [refreshUiState] para evitar saltos. */
    private var todayLastEffectiveReps: Int? = null
    private var previousLastEffectiveReps: Int? = null

    /** El usuario cambió a mano las reps de la serie actual: [refreshUiState] no las pisa. Se
     * limpia al avanzar de serie y al reiniciar el ejercicio. */
    private var repsTouched = false
    private var galleryJob: Job? = null
    private var completionCountdownJob: Job? = null
    private var loggedSetsJob: Job? = null

    /** Ids de las series/puntos de historial persistidos en esta sesión de pantalla (ver
     * [registerSet], que ya los guarda en Room de inmediato — no se espera a completar el
     * ejercicio, para no perderlos si el proceso muere en background, p. ej. al cancelar el timer
     * de descanso desde su notificación). Ya no se usan para saber qué borrar al salir — eso ahora
     * se hace por fecha (ver `RoutineSessionFinisher`/`discardExerciseData`) —, solo para saber si
     * hay algo pendiente de esta pantalla que auto-completar (ver [completeExercise] y
     * [refreshUiState]'s `hasPendingProgress`). */
    private val sessionLoggedSetIds = mutableListOf<String>()
    private val sessionHistoryPointIds = mutableListOf<String>()

    /** Id (slot) del ejercicio anterior/siguiente del día, o nulo si no hay — mismo orden
     * (`RoutineDay.exercises`) que ya usa `SessionMenuViewModel`. Alimentan los botones
     * "Anterior"/"Siguiente", que están siempre disponibles (la navegación entre ejercicios es
     * manual, no depende de si el actual está completo). */
    private var nextRoutineExerciseId: String? = null
    private var previousRoutineExerciseId: String? = null
    private var mobilityBlock: List<RoutineExercise> = emptyList()

    init {
        viewModelScope.launch {
            restTimerController.remainingSeconds.collect { remaining ->
                _uiState.update { it.copy(restRemainingSeconds = remaining) }
            }
        }

        // El descanso entre ejercicios vive en [RestSessionHolder] (sobrevive a la navegación y a
        // recrear este ViewModel): aquí solo se refleja si ESTE ejercicio lo arrancó.
        restSession.onExerciseEntered(exerciseId)
        viewModelScope.launch {
            restSession.session.collect { session ->
                val mine = session?.takeIf { it.kind == RestKind.BETWEEN_EXERCISES && it.ownerExerciseId == exerciseId }
                _uiState.update {
                    it.copy(
                        betweenExercisesRestActive = mine != null,
                        betweenExercisesRestFinished = mine?.finished == true,
                        restTotalSeconds = session?.totalSeconds ?: it.restTotalSeconds,
                    )
                }
            }
        }

        viewModelScope.launch {
            cardioTimerController.state.collect { timerState ->
                _uiState.update {
                    it.copy(
                        cardioUiState = (it.cardioUiState ?: CardioUiState()).copy(
                            timerState = timerState.status,
                            elapsedSeconds = timerState.elapsedSeconds,
                            graceSecondsRemaining = timerState.graceSecondsRemaining,
                            phaseStatus = CardioPhasePlanner.statusAt(cardioSchedule(), timerState.elapsedSeconds),
                            blockFinished = CardioPhasePlanner.isFinished(cardioSchedule(), timerState.elapsedSeconds),
                            totalSeconds = cardioSchedule().lastOrNull()?.endSecond,
                            display = CardioPhaseDisplays.at(cardioSchedule(), timerState.elapsedSeconds),
                        )
                    )
                }
            }
        }

        viewModelScope.launch {
            val routine = routineRepository.observeRoutine(routineId).first { it != null } ?: return@launch
            val day = routine.days.firstOrNull { it.id == dayId } ?: return@launch
            val exercise = day.exercises.firstOrNull { it.id == exerciseId } ?: return@launch

            routineExercise = exercise
            val exerciseIndex = day.exercises.indexOf(exercise)
            nextRoutineExerciseId = day.exercises.getOrNull(exerciseIndex + 1)?.id
            previousRoutineExerciseId = day.exercises.getOrNull(exerciseIndex - 1)?.id

            // Movilidad: el bloque (slots MOBILITY consecutivos) es UN solo paso de la sesión. Solo
            // se muestra (GIF, dosis, indicaciones) y se marca "Hecho". No hay plan de series, peso,
            // historial, progresión, sustitución ni descanso.
            if (exercise.exercise.type == ExerciseType.MOBILITY) {
                val exercises = day.exercises
                var first = exerciseIndex
                while (first > 0 && exercises[first - 1].exercise.type == ExerciseType.MOBILITY) first--
                var last = exerciseIndex
                while (last < exercises.lastIndex && exercises[last + 1].exercise.type == ExerciseType.MOBILITY) last++
                mobilityBlock = exercises.subList(first, last + 1)
                previousRoutineExerciseId = exercises.getOrNull(first - 1)?.id
                nextRoutineExerciseId = exercises.getOrNull(last + 1)?.id
                val movements = mobilityBlock.map { MobilityMovement(it.id, it.exercise, it.effectiveRepsLabel) }
                val index = (exerciseIndex - first).coerceIn(0, movements.lastIndex)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        exercise = exercise.exercise,
                        exerciseType = ExerciseType.MOBILITY,
                        plannedExercise = exercise,
                        previousExerciseId = previousRoutineExerciseId,
                        nextExerciseId = nextRoutineExerciseId,
                        mobilityMovements = movements,
                        mobilityIndex = index,
                    )
                }
                showMobilityMovement(index)
                return@launch
            }

            // Un ejercicio que sigue a un bloque de movilidad vuelve (Anterior) al inicio del bloque.
            if (exerciseIndex > 0 && day.exercises[exerciseIndex - 1].exercise.type == ExerciseType.MOBILITY) {
                var first = exerciseIndex - 1
                while (first > 0 && day.exercises[first - 1].exercise.type == ExerciseType.MOBILITY) first--
                previousRoutineExerciseId = day.exercises[first].id
            }

            // El plan de series (warmup/approach/effective) solo aplica a peso — un ejercicio de
            // cardio se resuelve enteramente dentro del `collect` de abajo, sin `SetPlanner`.
            if (exercise.exercise.type == ExerciseType.STRENGTH) {
                val restTimerSeconds = settingsRepository.observeSettings().first().restTimerSeconds
                plan = SetPlanner.buildPlan(exercise, restTimerSeconds)
                _uiState.update { it.copy(hasWarmupOrApproach = SetPlanner.hasWarmupOrApproach(plan)) }

                val existingLogged = setRepository.observeLoggedSets(exercise.id, currentDateProvider.today()).first()
                planIndex = existingLogged.size.coerceAtMost(plan.size)
                loggedSetSeq = existingLogged.size
                // Alimenta el modal de edición; se mantiene al día con altas, ediciones y descartes.
                loggedSetsJob = viewModelScope.launch {
                    setRepository.observeLoggedSets(exercise.id, currentDateProvider.today()).collect { sets ->
                        _uiState.update { it.copy(loggedSets = LoggedSetEditing.toEditable(sets)) }
                    }
                }
            }

            workoutSessionRepository.observeSubstitution(exercise.id).collect { substitution ->
                substitutedExercise = substitution
                val activeExercise = substitution ?: exercise.exercise
                _uiState.update { it.copy(exerciseType = activeExercise.type) }

                if (activeExercise.type == ExerciseType.CARDIO) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            exercise = activeExercise,
                            // Sin esto la lista "Fases del bloque" del cardio nunca se mostraba.
                            plannedExercise = exercise,
                            previousExerciseId = previousRoutineExerciseId,
                            nextExerciseId = nextRoutineExerciseId,
                            // Con el timer detenido ya se muestra la fase inicial (p. ej. 5:00 y su tarjeta),
                            // no un 00:00 hasta pulsar Iniciar.
                            cardioUiState = (it.cardioUiState ?: CardioUiState()).let { c ->
                                if (c.timerState == CardioTimerStatus.STOPPED) {
                                    val schedule = cardioSchedule()
                                    c.copy(
                                        phaseStatus = CardioPhasePlanner.statusAt(schedule, 0),
                                        display = CardioPhaseDisplays.at(schedule, 0),
                                        totalSeconds = schedule.lastOrNull()?.endSecond,
                                    )
                                } else c
                            },
                        )
                    }
                    loadCardioSessions(activeExercise)

                    galleryJob?.cancel()
                    galleryJob = viewModelScope.launch {
                        galleryRepository.observeGallery(activeExercise.id).collect { items ->
                            _uiState.update { it.copy(galleryItems = items) }
                        }
                    }
                    return@collect
                }

                loadSuggestedRepsSources(activeExercise)
                val lastWeight = resolveSuggestedWeight(activeExercise)
                // Decisión tomada al terminar este ejercicio la última vez: subir abre el sheet con
                // el peso anterior + un paso; bajar resta un paso sin preguntar; igual reutiliza.
                val lastDecision = progressionRepository.lastDecision(activeExercise.id)
                if (!weightTouched) {
                    effectiveWeightKg = when {
                        lastWeight != null && lastDecision == ProgressionDecision.DOWN ->
                            maxOf(lastWeight - SetPlanner.WEIGHT_STEP_KG, minOf(SetPlanner.WEIGHT_STEP_KG, lastWeight))
                        else -> SetPlanner.suggestedEffectiveWeight(lastWeight)
                    }
                    manualStageWeightOverrideKg = null
                }
                val wantsIncrease = lastWeight != null && lastDecision == ProgressionDecision.UP
                _uiState.update {
                    it.copy(
                        lastLoggedWeightKg = lastWeight,
                        // Sin calentamiento ni aproximación no hay nada que derivar del peso de trabajo.
                        needsWeightPrompt = (lastWeight == null || wantsIncrease) && !weightTouched &&
                            activeExercise.type == ExerciseType.STRENGTH && SetPlanner.hasWarmupOrApproach(plan),
                        weightPromptSuggestionKg = if (wantsIncrease) lastWeight!! + SetPlanner.WEIGHT_STEP_KG else null,
                        previousExerciseId = previousRoutineExerciseId,
                        nextExerciseId = nextRoutineExerciseId,
                    )
                }
                refreshUiState()
                loadHistorySummaries(activeExercise)
                loadPreviousSession(activeExercise)

                galleryJob?.cancel()
                galleryJob = viewModelScope.launch {
                    galleryRepository.observeGallery(activeExercise.id).collect { items ->
                        _uiState.update { it.copy(galleryItems = items) }
                    }
                }
            }
        }
    }

    /** Peso efectivo sugerido: el último registrado para el ejercicio, o para alguno de sus
     * sustitutos si no hay historial propio (ver `docs/DESIGN_DOC.md#modelo-de-datos-borrador`). */
    private suspend fun resolveSuggestedWeight(exercise: Exercise): Double? {
        historyRepository.lastWeightKg(exercise.id)?.let { return it }
        val substitutes = substituteRepository.substitutesFor(exercise.id)
        return substitutes.firstNotNullOfOrNull { historyRepository.lastWeightKg(it.id) }
    }

    /** Lee el historial del ejercicio mostrado (un sustituto tiene el suyo, no el del original). */
    private suspend fun loadSuggestedRepsSources(activeExercise: Exercise) {
        val points = historyRepository.observeHistory(activeExercise.id).first()
        val today = currentDateProvider.today()
        todayLastEffectiveReps = SuggestedReps.todayLastEffectiveReps(points, activeExercise.id, today)
        previousLastEffectiveReps = SuggestedReps.previousLastEffectiveReps(points, activeExercise.id, today)
    }

    private var previousSessionJob: Job? = null

    private fun loadPreviousSession(activeExercise: Exercise) {
        previousSessionJob?.cancel()
        previousSessionJob = viewModelScope.launch {
            val today = currentDateProvider.today()
            historyRepository.observeHistory(activeExercise.id).collect { points ->
                val effective = points.filter { it.type == SetType.EFFECTIVE && it.date < today }
                val lastDate = effective.maxOfOrNull { it.date }
                val session = lastDate?.let { date -> PreviousSession(date, effective.filter { it.date == date }.sortedBy { it.id }) }
                _uiState.update { it.copy(previousSession = session) }
            }
        }
    }

    /** Suma [seconds] al descanso en curso (o arranca uno de esa duración si no hay). */
    /** Agrega una foto o video propio a la galería del ejercicio en curso. */
    fun addGalleryMedia(uri: String, isVideo: Boolean) {
        val exerciseId = _uiState.value.exercise?.id ?: return
        viewModelScope.launch { galleryRepository.addMedia(exerciseId, uri, isVideo) }
    }

    fun addRestSeconds(seconds: Int) {
        if (restSession.session.value != null) {
            restSession.extend(seconds)
            return
        }
        // Sin descanso en curso arranca el propio del ejercicio (el que muestra "Objetivo").
        startRestTimer(routineExercise?.restSeconds ?: seconds)
    }

    /** Salta el descanso en curso (cancela y limpia el globo). */
    fun skipRest() = restSession.close()

    /** Descanso entre ejercicios: arranca (o reinicia con otra duración) la cuenta regresiva. */
    private fun startBetweenExercisesRest(totalSeconds: Int) {
        restSession.start(RestKind.BETWEEN_EXERCISES, exerciseId, totalSeconds)
    }

    /** "Siguiente ejercicio": navega al siguiente del día SIN tocar el descanso en curso (el globo
     * sigue contando); si ya había terminado, se limpia el aviso. */
    fun goToNextExercise() {
        val target = nextRoutineExerciseId ?: return
        if (restSession.session.value?.finished == true) restSession.close()
        _uiState.update { it.copy(autoAdvanceToExerciseId = target) }
    }

    /** Historial del ejercicio activo y de cada uno de sus sustitutos, por separado — cada uno
     * mantiene su propio peso/progreso independiente (tab "Historial"). */
    private fun loadHistorySummaries(activeExercise: Exercise) {
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            val substitutes = substituteRepository.substitutesFor(activeExercise.id)
            val exercises = listOf(activeExercise) + substitutes
            val historyByExercise = combine(exercises.map { historyRepository.observeHistory(it.id) }) { it }
            val notesByExerciseFlow = combine(exercises.map { notesRepository.observeNotes(it.id) }) { it }
            combine(historyByExercise, notesByExerciseFlow) { pointsByExercise, notesByExercise ->
                exercises.mapIndexed { index, ex ->
                    val points = pointsByExercise[index]
                    val notes = notesByExercise[index]
                    ExerciseHistorySummary(
                        exerciseId = ex.id,
                        exerciseName = ex.name,
                        maxWeightKg = ExerciseHistoryAnalytics.maxEffectiveWeightKg(points),
                        totalVolumeKg = ExerciseHistoryAnalytics.totalEffectiveVolumeKg(points),
                        recentSessions = ExerciseHistoryAnalytics.recentSessions(points),
                        notesByDate = notes.associate { note -> note.date to note.text },
                    )
                }
            }.collect { summaries -> _uiState.update { it.copy(historySummaries = summaries) } }
        }
    }

    /** Historial de sesiones de cardio del ejercicio activo — sin analítica agregada, solo la
     * lista cruda (ver alcance excluido en el plan: sin promedios/tendencias). Reutiliza
     * [historyJob] porque, para un mismo ViewModel, solo uno de los dos flujos (peso o cardio)
     * está activo a la vez según [ActiveExerciseUiState.exerciseType]. */
    private fun loadCardioSessions(activeExercise: Exercise) {
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            cardioSessionRepository.observeSessions(activeExercise.id).collect { sessions ->
                _uiState.update { it.copy(cardioSessions = sessions) }
            }
        }
    }

    /** Fases del bloque de cardio del ejercicio planificado (vacío si se sustituyó por otro
     * ejercicio — las fases son del original — o si es cardio libre). */
    private fun cardioPhases(): List<CardioPhase> =
        if (substitutedExercise != null) emptyList() else routineExercise?.cardioPhases.orEmpty()

    private fun cardioSchedule() = CardioPhasePlanner.buildSchedule(cardioPhases())

    fun startCardioTimer() = cardioTimerController.start(cardioPhases())
    fun pauseCardioTimer() = cardioTimerController.pause()
    fun resumeCardioTimer() = cardioTimerController.resume()
    fun stopCardioTimer() = cardioTimerController.stop()
    /** Cancela la cuenta atrás de 5 s previa al inicio: no se registra nada. */
    fun cancelCardioGrace() = cardioTimerController.cancelGrace()

    fun onDistanceInputChanged(text: String) {
        _uiState.update { it.copy(cardioUiState = (it.cardioUiState ?: CardioUiState()).copy(distanceKmInput = text)) }
    }

    fun onHeartRateInputChanged(text: String) {
        _uiState.update {
            it.copy(cardioUiState = (it.cardioUiState ?: CardioUiState()).copy(avgHeartRateInput = text))
        }
    }

    fun onCaloriesInputChanged(text: String) {
        _uiState.update { it.copy(cardioUiState = (it.cardioUiState ?: CardioUiState()).copy(caloriesInput = text)) }
    }

    /** Guarda la sesión de cardio completa (duración la da el timer; distancia/ritmo/calorías
     * quedan `null` si el usuario no las completó) y avanza al siguiente ejercicio, igual que
     * [completeExercise] para el flujo de peso. Detiene el timer solo si seguía corriendo/pausado
     * — llamar `stop()` sobre un timer ya detenido reinicia el foreground service sin que este
     * llegue a llamar `startForeground()`, lo cual crashea. */
    fun completeCardioSession() {
        val exercise = routineExercise ?: return
        val cardio = _uiState.value.cardioUiState ?: return
        if (!cardio.canComplete) return
        val displayExercise = substitutedExercise ?: exercise.exercise
        if (cardio.timerState != CardioTimerStatus.STOPPED) cardioTimerController.stop()

        viewModelScope.launch {
            cardioSessionRepository.addSession(
                CardioSession(
                    id = "${displayExercise.id}-${loggedSetSeq++}",
                    exerciseId = displayExercise.id,
                    date = currentDateProvider.today(),
                    durationSeconds = cardio.elapsedSeconds,
                    distanceKm = cardio.distanceKmInput.toDoubleOrNull(),
                    avgHeartRate = cardio.avgHeartRateInput.toIntOrNull(),
                    calories = cardio.caloriesInput.toIntOrNull(),
                )
            )
            _uiState.update { it.copy(cardioUiState = CardioUiState(), autoAdvanceToExerciseId = nextRoutineExerciseId) }
        }
    }

    /** Muestra el movimiento [index] del bloque de movilidad (flechas del stepper). */
    fun selectMobilityMovement(index: Int) {
        if (_uiState.value.exerciseType != ExerciseType.MOBILITY) return
        if (index !in mobilityBlock.indices) return
        _uiState.update { it.copy(mobilityIndex = index) }
        showMobilityMovement(index)
    }

    private fun showMobilityMovement(index: Int) {
        val slot = mobilityBlock.getOrNull(index) ?: return
        _uiState.update { it.copy(exercise = slot.exercise, plannedExercise = slot, galleryItems = emptyList()) }
        galleryJob?.cancel()
        galleryJob = viewModelScope.launch {
            galleryRepository.observeGallery(slot.exercise.id).collect { items ->
                _uiState.update { it.copy(galleryItems = items) }
            }
        }
    }

    /** "Hecho" (o "Saltar") en la movilidad: pasa al primer ejercicio que no es de movilidad del
     * día. No registra nada ni dispara descanso (el descanso entre ejercicios solo sale de
     * [completeExercise]); saltar y terminar son lo mismo porque nada de la movilidad se persiste. */
    fun completeMobility() {
        if (_uiState.value.exerciseType != ExerciseType.MOBILITY) return
        val target = nextRoutineExerciseId ?: return
        _uiState.update { it.copy(autoAdvanceToExerciseId = target) }
    }

    /** Edición del campo de peso efectivo: el texto se refleja tal cual (permite quedar
     * vacío mientras se edita); el valor comprometido ([effectiveWeightKg], usado por la
     * lógica de plan/registro) solo se actualiza cuando el texto parsea a un número válido. */
    fun onEffectiveWeightInputChanged(text: String) {
        _uiState.update { it.copy(effectiveWeightInput = text) }
        text.toDoubleOrNull()?.let { parsed ->
            weightTouched = true
            // Un peso de trabajo nuevo vuelve a derivar el calentamiento de la serie en curso.
            manualStageWeightOverrideKg = null
            effectiveWeightKg = parsed.coerceAtLeast(0.0)
            recomputeStageWeight()
        }
    }

    /** Si el campo de peso efectivo queda vacío al perder el foco, se restaura a 1. */
    fun onEffectiveWeightFocusChanged(isFocused: Boolean) {
        if (isFocused || _uiState.value.effectiveWeightInput.isNotBlank()) return
        effectiveWeightKg = 1.0
        _uiState.update { it.copy(effectiveWeightInput = formatWeight(1.0)) }
        recomputeStageWeight()
    }

    /** Mismo criterio que [onEffectiveWeightInputChanged] para el peso sugerido de la etapa
     * actual (cuando la etapa no es efectiva) o, si lo es, delega en el peso efectivo. */
    fun onStageWeightInputChanged(text: String) {
        _uiState.update { it.copy(currentStageWeightInput = text) }
        text.toDoubleOrNull()?.let { parsed ->
            if (_uiState.value.currentStageWeightIsEffective) {
                weightTouched = true
                effectiveWeightKg = parsed.coerceAtLeast(0.0)
            } else {
                manualStageWeightOverrideKg = parsed.coerceAtLeast(0.0)
            }
            recomputeStageWeight()
        }
    }

    /** Si el campo de peso de etapa queda vacío al perder el foco, se restaura a 1. */
    fun onStageWeightFocusChanged(isFocused: Boolean) {
        if (isFocused || _uiState.value.currentStageWeightInput.isNotBlank()) return
        if (_uiState.value.currentStageWeightIsEffective) {
            effectiveWeightKg = 1.0
        } else {
            manualStageWeightOverrideKg = 1.0
        }
        _uiState.update { it.copy(currentStageWeightInput = formatWeight(1.0)) }
        recomputeStageWeight()
    }

    fun incrementReps() {
        repsTouched = true
        _uiState.update { it.copy(currentReps = it.currentReps + 1, currentRepsInput = "${it.currentReps + 1}") }
    }

    fun decrementReps() {
        repsTouched = true
        _uiState.update {
            val newReps = (it.currentReps - 1).coerceAtLeast(0)
            it.copy(currentReps = newReps, currentRepsInput = "$newReps")
        }
    }

    /** Edición directa por teclado del campo de reps, además de los botones +/-. Mismo
     * criterio que [onEffectiveWeightInputChanged]: el texto se refleja tal cual, el valor
     * comprometido solo se actualiza cuando parsea. */
    fun onRepsInputChanged(text: String) {
        repsTouched = true
        _uiState.update { it.copy(currentRepsInput = text) }
        text.toIntOrNull()?.let { parsed ->
            _uiState.update { it.copy(currentReps = parsed.coerceAtLeast(0)) }
        }
    }

    /** Si el campo de reps queda vacío al perder el foco, se restaura a 1. */
    fun onRepsFocusChanged(isFocused: Boolean) {
        if (isFocused || _uiState.value.currentRepsInput.isNotBlank()) return
        repsTouched = true
        _uiState.update { it.copy(currentReps = 1, currentRepsInput = "1") }
    }

    /** Recalcula solo el peso de etapa derivado del peso efectivo/override manual, sin tocar
     * fase, reps ni completitud — se usa mientras el usuario edita los campos de peso, para no
     * pisar lo que está tipeando en otros campos (ver [refreshUiState] para el recálculo
     * completo que sí corresponde al avanzar de etapa). */
    /** Confirma el peso de trabajo pedido en el sheet inicial: los calentamientos se derivan de él. */
    fun confirmWeightPrompt(kg: Double) {
        weightTouched = true
        effectiveWeightKg = kg.coerceAtLeast(0.0)
        manualStageWeightOverrideKg = null
        _uiState.update { it.copy(needsWeightPrompt = false) }
        refreshUiState()
    }

    /** "Omitir": se queda con el peso por defecto y no vuelve a preguntar en esta pantalla. */
    fun skipWeightPrompt() {
        weightTouched = true
        _uiState.update { it.copy(needsWeightPrompt = false) }
    }

    /**
     * Corrige reps y peso de series YA registradas hoy (no cambia su cantidad ni el plan). Guarda
     * todo junto: si algún valor es inválido no se guarda nada. Actualiza el [LoggedSet] y su punto
     * de historial (mismo sufijo de id que crea [registerSet]) sin duplicar filas, y refresca
     * progreso/sugerencias sin tocar el descanso en curso.
     */
    fun saveEditedSets(edits: List<SetEdit>) {
        val exercise = routineExercise ?: return
        if (_uiState.value.exerciseType != ExerciseType.STRENGTH || edits.isEmpty()) return
        if (edits.any { !LoggedSetEditing.isValid(it.reps, it.weightKg) }) return
        val displayExercise = substitutedExercise ?: exercise.exercise
        viewModelScope.launch {
            val today = currentDateProvider.today()
            val current = setRepository.observeLoggedSets(exercise.id, today).first().associateBy { it.id }
            val candidates = listOf(displayExercise, exercise.exercise).distinctBy { it.id }
            val historyByExercise = candidates.associate { it.id to historyRepository.observeHistoryForDate(it.id, today).first() }
            edits.forEach { edit ->
                val set = current[edit.id] ?: return@forEach
                setRepository.logSet(set.copy(reps = edit.reps, weightKg = edit.weightKg))
                val suffix = set.id.removePrefix("${exercise.id}-")
                // El punto de historial cuelga del ejercicio mostrado al registrar (puede ser un sustituto).
                val existing = candidates.firstNotNullOfOrNull { ex ->
                    historyByExercise[ex.id]?.firstOrNull { it.id == "${ex.id}-$suffix" }
                }
                val point = existing ?: HistoryPoint(
                    id = "${displayExercise.id}-$suffix", exerciseId = displayExercise.id,
                    date = today, type = set.type, reps = edit.reps, weightKg = edit.weightKg,
                )
                historyRepository.updateHistoryPoint(point.copy(reps = edit.reps, weightKg = edit.weightKg))
            }
            val points = historyRepository.observeHistory(displayExercise.id).first()
            todayLastEffectiveReps = SuggestedReps.todayLastEffectiveReps(points, displayExercise.id, today)
            // Las reps efectivas de hoy alimentan la sugerencia de progresión.
            todayEffectiveReps.clear()
            todayEffectiveReps += setRepository.observeLoggedSets(exercise.id, today).first()
                .filter { it.type == SetType.EFFECTIVE }
                .sortedBy { LoggedSetEditing.sequenceOf(it.id) }
                .map { it.reps }
            refreshUiState()
        }
    }

    private fun suggestedProgression(exercise: RoutineExercise, effectiveSetsTotal: Int): ProgressionDecision? {
        val max = exercise.repsMax ?: exercise.repsMin ?: return null
        val reps = todayEffectiveReps
        return if (reps.size >= effectiveSetsTotal && effectiveSetsTotal > 0 && reps.all { it >= max }) {
            ProgressionDecision.UP
        } else null
    }

    /** Peso derivado de una etapa que no es efectiva. Con el esquema estructurado se redondea a
     * discos (2,5 kg); el esquema heredado conserva el cálculo exacto de siempre. */
    private fun derivedStageWeight(set: PlannedSet): Double {
        val raw = set.weightFactor * effectiveWeightKg
        return if (routineExercise?.hasStructuredScheme == true) SetPlanner.roundToIncrement(raw) else raw
    }

    private fun recomputeStageWeight() {
        val current = plan.getOrNull(planIndex)
        val stageWeightKg = when {
            current == null -> effectiveWeightKg
            current.type == SetType.EFFECTIVE -> effectiveWeightKg
            else -> manualStageWeightOverrideKg ?: derivedStageWeight(current)
        }
        _uiState.update { it.copy(effectiveWeightKg = effectiveWeightKg, currentStageWeightKg = stageWeightKg) }
    }

    fun registerSet() {
        val exercise = routineExercise ?: return
        val current = plan.getOrNull(planIndex) ?: return
        val state = _uiState.value
        val displayExercise = substitutedExercise ?: exercise.exercise
        val seq = loggedSetSeq++

        val loggedSet = LoggedSet(
            id = "${exercise.id}-$seq",
            routineExerciseId = exercise.id,
            type = current.type,
            reps = state.currentReps,
            weightKg = state.currentStageWeightKg,
            date = currentDateProvider.today(),
        )
        val historyPoint = HistoryPoint(
            id = "${displayExercise.id}-$seq",
            exerciseId = displayExercise.id,
            date = currentDateProvider.today(),
            type = current.type,
            reps = state.currentReps,
            weightKg = state.currentStageWeightKg,
        )
        sessionLoggedSetIds += loggedSet.id
        sessionHistoryPointIds += historyPoint.id
        if (current.type == SetType.EFFECTIVE) {
            todayEffectiveReps += state.currentReps
            todayLastEffectiveReps = state.currentReps
        }
        repsTouched = false

        // Se persiste de inmediato (no se espera a "Completar ejercicio") para no perder la
        // serie si el proceso muere en background — ver comentario de [sessionLoggedSetIds].
        viewModelScope.launch {
            setRepository.logSet(loggedSet)
            historyRepository.addHistoryPoint(historyPoint)
        }

        planIndex++
        manualStageWeightOverrideKg = null
        // Solo las series efectivas que NO son la última disparan descanso: calentamiento y
        // aproximación no lo requieren (basta el tiempo de cargar el peso; queda el botón rápido
        // "Descanso" a mano), y tras la última efectiva sigue la elección de progresión y el
        // descanso entre ejercicios, que no debe duplicarse con un descanso de serie.
        if (shouldStartRestAfter(current.type, isLastSetOfPlan = planIndex >= plan.size)) {
            startRestTimer(current.restSeconds)
        } else {
            restSession.cancelSetRest()
        }
        refreshUiState()
    }

    private fun shouldStartRestAfter(type: SetType, isLastSetOfPlan: Boolean): Boolean =
        type == SetType.EFFECTIVE && !isLastSetOfPlan

    /** Cuenta regresiva que arranca sola apenas [refreshUiState] detecta que no quedan series
     * planificadas — da tiempo a tocar "Completar ejercicio" antes de que dispare sola. */
    private fun startCompletionCountdown() {
        completionCountdownJob?.cancel()
        completionCountdownJob = viewModelScope.launch {
            for (remaining in COMPLETION_COUNTDOWN_SECONDS downTo 1) {
                _uiState.update { it.copy(completionCountdownSeconds = remaining) }
                delay(1_000)
            }
            completeExercise()
        }
    }

    /** Marca el ejercicio como completo y a qué ejercicio avanzar — las series ya se persistieron
     * una a una en [registerSet], acá solo se cierra la sesión. La pantalla consume
     * [ActiveExerciseUiState.autoAdvanceToExerciseId] una sola vez y navega (ver
     * [consumeAutoAdvance]). Se puede llamar tanto desde el botón "Completar ejercicio" como desde
     * el propio countdown al llegar a 0; es seguro llamarla dos veces (la segunda no encuentra
     * nada pendiente de esta sesión). */
    fun completeExercise() {
        completionCountdownJob?.cancel()
        completionCountdownJob = null
        if (sessionLoggedSetIds.isEmpty() && sessionHistoryPointIds.isEmpty()) return

        // Sin decisión explícita cuenta como "igual": solo un "subir" elegido abre el sheet la
        // próxima vez, y una decisión vieja no debe sobrevivir a una sesión que no la renovó.
        if (_uiState.value.exerciseType == ExerciseType.STRENGTH && _uiState.value.progressionDecision == null) {
            saveProgression(ProgressionDecision.SAME)
        }

        sessionLoggedSetIds.clear()
        sessionHistoryPointIds.clear()
        if (_uiState.value.exerciseType == ExerciseType.STRENGTH && nextRoutineExerciseId != null) {
            // Hay otro ejercicio: se propone el descanso entre ejercicios en vez de avanzar solo.
            _uiState.update { it.copy(completionCountdownSeconds = null) }
            val finished = substitutedExercise ?: routineExercise?.exercise
            startBetweenExercisesRest(BetweenExercisesRest.secondsFor(finished?.mechanics))
        } else {
            _uiState.update {
                it.copy(completionCountdownSeconds = null, autoAdvanceToExerciseId = nextRoutineExerciseId)
            }
        }
    }

    /** El usuario elige qué hacer con el peso la próxima vez; se guarda al instante y arranca la
     * cuenta regresiva para avanzar (se puede adelantar con "Completar ejercicio"). */
    fun chooseProgression(decision: ProgressionDecision) {
        _uiState.update { it.copy(progressionDecision = decision) }
        saveProgression(decision)
        if (sessionLoggedSetIds.isEmpty() && sessionHistoryPointIds.isEmpty()) return
        // Con ejercicio siguiente se abre el descanso entre ejercicios (sin cuenta de 3 s); en el
        // último ejercicio se conserva la cuenta regresiva que cierra y termina como siempre.
        if (nextRoutineExerciseId != null) completeExercise() else startCompletionCountdown()
    }

    private fun saveProgression(decision: ProgressionDecision) {
        val exercise = substitutedExercise ?: routineExercise?.exercise ?: return
        viewModelScope.launch { progressionRepository.saveDecision(exercise.id, decision, currentDateProvider.today()) }
    }

    /** La pantalla la llama apenas consume [ActiveExerciseUiState.autoAdvanceToExerciseId] para
     * navegar — evita navegar de nuevo en la siguiente recomposición. */
    fun consumeAutoAdvance() {
        _uiState.update { it.copy(autoAdvanceToExerciseId = null) }
    }

    /** El descanso corre en [RestTimerController] (respaldado por un foreground service) para
     * sobrevivir a que la app se minimice y para poder notificar con sonido al terminar. Ya no
     * avanza de ejercicio solo al llegar a cero — el usuario navega manualmente con los botones
     * "Anterior"/"Siguiente" (ver [ActiveExerciseUiState.previousExerciseId]/[nextExerciseId]). */
    private fun startRestTimer(totalSeconds: Int) {
        restSession.start(RestKind.SET, exerciseId, totalSeconds)
    }

    /** Termina la rutina conservando todo lo registrado hoy — ver
     * [RoutineSessionFinisher.saveAndFinish]. Se llama tanto desde el modal de terminar rutina
     * (back del sistema) eligiendo "Guardar" como, potencialmente, con progreso a medias del
     * ejercicio en curso: a diferencia de [discardAndFinishRoutine], no borra nada. */
    fun saveAndFinishRoutine() {
        completionCountdownJob?.cancel()
        completionCountdownJob = null
        sessionLoggedSetIds.clear()
        sessionHistoryPointIds.clear()
        viewModelScope.launch { routineSessionFinisher.saveAndFinish() }
    }

    /** Termina la rutina descartando TODO lo registrado hoy en la sesión (cualquier ejercicio del
     * día, no solo el actual) — ver [RoutineSessionFinisher.discardAndFinish]. Se llama al elegir
     * "Descartar" en el modal de terminar rutina (back del sistema). */
    fun discardAndFinishRoutine() {
        completionCountdownJob?.cancel()
        completionCountdownJob = null
        sessionLoggedSetIds.clear()
        sessionHistoryPointIds.clear()
        viewModelScope.launch { routineSessionFinisher.discardAndFinish() }
    }

    /** Descarta todo lo registrado **hoy** para este ejercicio (completo o a medias) y lo deja
     * como si no se hubiera tocado — a diferencia de [endRoutine], no toca otros ejercicios ni
     * termina la rutina. Sirve tanto para rehacer un ejercicio dentro del mismo día como para
     * destrabar uno que quedó "completado" de una sesión previa antes de este fix. */
    fun discardExerciseData() {
        val exercise = routineExercise ?: return
        val displayExercise = substitutedExercise ?: exercise.exercise
        completionCountdownJob?.cancel()
        completionCountdownJob = null
        if (_uiState.value.betweenExercisesRestActive) restSession.close()
        viewModelScope.launch {
            val today = currentDateProvider.today()
            setRepository.deleteLoggedSetsForDate(exercise.id, today)
            historyRepository.deleteHistoryForDate(displayExercise.id, today)
            sessionLoggedSetIds.clear()
            sessionHistoryPointIds.clear()
            todayEffectiveReps.clear()
            todayLastEffectiveReps = null
            repsTouched = false
            planIndex = 0
            loggedSetSeq = 0
            manualStageWeightOverrideKg = null
            refreshUiState()
        }
    }

    private fun refreshUiState() {
        val exercise = routineExercise ?: return
        val displayExercise = substitutedExercise ?: exercise.exercise
        val current = plan.getOrNull(planIndex)
        val stageWeightKg = when {
            current == null -> effectiveWeightKg
            current.type == SetType.EFFECTIVE -> effectiveWeightKg
            else -> manualStageWeightOverrideKg ?: derivedStageWeight(current)
        }
        val effectiveSetsDone = plan.take(planIndex).count { it.type == SetType.EFFECTIVE }
        val effectiveSetsTotal = plan.count { it.type == SetType.EFFECTIVE }

        val newReps = when {
            current == null || repsTouched -> _uiState.value.currentReps
            else -> SuggestedReps.resolve(current, todayLastEffectiveReps, previousLastEffectiveReps)
        }

        _uiState.update { state ->
            state.copy(
                isLoading = false,
                exercise = displayExercise,
                phases = buildPhaseStatuses(current?.type),
                effectiveWeightKg = effectiveWeightKg,
                effectiveWeightInput = formatWeight(effectiveWeightKg),
                currentSet = current,
                currentStageWeightKg = stageWeightKg,
                currentStageWeightInput = formatWeight(stageWeightKg),
                currentStageWeightIsEffective = current?.type == SetType.EFFECTIVE,
                currentReps = newReps,
                currentRepsInput = "$newReps",
                effectiveSetsDone = effectiveSetsDone,
                effectiveSetsTotal = effectiveSetsTotal,
                isComplete = current == null,
                hasLoggedDataToday = planIndex > 0,
                plannedExercise = exercise,
                suggestedDecision = suggestedProgression(exercise, effectiveSetsTotal),
            )
        }

        val hasPendingProgress = sessionLoggedSetIds.isNotEmpty() || sessionHistoryPointIds.isNotEmpty()
        // En ejercicios de fuerza la cuenta regresiva no arranca sola: primero se elige qué hacer
        // con el peso (ver [chooseProgression]); el cardio conserva el avance automático.
        if (current == null && hasPendingProgress && displayExercise.type != ExerciseType.STRENGTH) {
            // Solo arranca la cuenta regresiva si hay algo pendiente de esta sesión — si se
            // reabre un ejercicio ya completado antes (nada pendiente), se queda en el mensaje
            // estático de completado sin disparar un guardado/avance vacío.
            startCompletionCountdown()
        } else {
            completionCountdownJob?.cancel()
            completionCountdownJob = null
            _uiState.update { it.copy(completionCountdownSeconds = null) }
        }
    }

    private fun formatWeight(kg: Double): String = "%.1f".format(kg)

    private fun buildPhaseStatuses(currentType: SetType?): List<PhaseStatus> =
        SetType.entries.map { type ->
            val itemsOfType = plan.filter { it.type == type }
            val lastIndexOfType = plan.indexOfLast { it.type == type }
            val state = when {
                type == currentType -> PhaseState.ACTIVE
                itemsOfType.isEmpty() || lastIndexOfType < planIndex -> PhaseState.DONE
                else -> PhaseState.PENDING
            }
            PhaseStatus(type, state)
        }
}
