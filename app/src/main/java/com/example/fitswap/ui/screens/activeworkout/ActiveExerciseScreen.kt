package com.example.fitswap.ui.screens.activeworkout

import com.example.fitswap.ui.components.NumericTextField
import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.fitswap.domain.logic.CardioStageState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Card
import com.example.fitswap.domain.logic.CardioPhaseDisplays
import com.example.fitswap.domain.logic.CardioPhaseDisplay
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.fitswap.domain.logic.HistorySession
import com.example.fitswap.domain.model.CardioSession
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.ExerciseType
import com.example.fitswap.domain.model.GalleryItem
import com.example.fitswap.domain.model.PlannedSet
import com.example.fitswap.domain.logic.BetweenExercisesRest
import com.example.fitswap.domain.model.ProgressionDecision
import com.example.fitswap.domain.model.SetType
import com.example.fitswap.timer.CardioTimerStatus
import com.example.fitswap.ui.common.AppTopBar
import com.example.fitswap.ui.common.ConfirmDialog
import com.example.fitswap.ui.common.FinishRoutineDialog
import com.example.fitswap.ui.common.MenuNavigationIcon
import kotlinx.coroutines.launch

@Composable
fun ActiveExerciseScreen(
    onRoutineFinished: () -> Unit,
    onSwapExercise: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenDrawer: () -> Unit,
    isDrawerOpen: () -> Boolean = { false },
    onCloseDrawer: () -> Unit = {},
    onPreviousExercise: (exerciseId: String) -> Unit,
    onNextExercise: (exerciseId: String) -> Unit,
    viewModel: ActiveExerciseViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(pageCount = { 3 })
    val pagerScope = rememberCoroutineScope()
    var showFinishRoutineDialog by remember { mutableStateOf(false) }
    var showWeightSheet by remember { mutableStateOf(false) }
    var showEditSetsSheet by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {}
    )
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            if (granted != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Con el menú lateral abierto, "atrás" lo cierra (este handler, al ser más interno, le ganaba
    // al del drawer y abría directamente el diálogo de terminar rutina).
    BackHandler { if (isDrawerOpen()) onCloseDrawer() else showFinishRoutineDialog = true }

    Scaffold(
        topBar = {
            AppTopBar(
                title = if (uiState.exerciseType == ExerciseType.MOBILITY) "Movilidad" else uiState.exercise?.name.orEmpty(),
                navigationIcon = { MenuNavigationIcon(onMenuClick = onOpenDrawer) },
            )
        },
        bottomBar = {
            NextPreviousBar(
                previousExerciseId = uiState.previousExerciseId,
                nextExerciseId = uiState.nextExerciseId,
                onPreviousExercise = onPreviousExercise,
                onNextExercise = onNextExercise,
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!uiState.isLoading && uiState.exerciseType != ExerciseType.MOBILITY) {
                ExerciseQuickActions(
                    restRunning = uiState.restRemainingSeconds != null,
                    weightEnabled = uiState.exerciseType == ExerciseType.STRENGTH && uiState.hasWarmupOrApproach,
                    editEnabled = uiState.exerciseType == ExerciseType.STRENGTH,
                    onSwap = onSwapExercise,
                    onWeight = { showWeightSheet = true },
                    onAddRest = { viewModel.addRestSeconds(30) },
                    onNotes = onOpenNotes,
                    onEdit = { showEditSetsSheet = true },
                )
            }
            // Visible en TODAS las pestañas y tipos de ejercicio (fuerza, cardio, movilidad) mientras
            // corra un descanso, sea el de la serie, el rápido o el de entre ejercicios; el de entre
            // ejercicios de fuerza ya tiene su propia tarjeta en TrainingTab.
            val betweenCardShown = uiState.betweenExercisesRestActive && uiState.isComplete &&
                uiState.exerciseType == ExerciseType.STRENGTH
            uiState.restRemainingSeconds?.takeIf { !betweenCardShown }?.let { remaining ->
                RestTimerBanner(
                    remainingSeconds = remaining,
                    onAddRest = { viewModel.addRestSeconds(30) },
                    onSkipRest = viewModel::skipRest,
                )
            }
            SecondaryTabRow(selectedTabIndex = pagerState.currentPage) {
                Tab(
                    selected = pagerState.currentPage == 0,
                    onClick = { pagerScope.launch { pagerState.animateScrollToPage(0) } },
                    text = { Text("Entrenamiento") },
                    modifier = Modifier.testTag("tab_entrenamiento")
                )
                Tab(
                    selected = pagerState.currentPage == 1,
                    onClick = { pagerScope.launch { pagerState.animateScrollToPage(1) } },
                    text = { Text("Técnica") },
                    modifier = Modifier.testTag("tab_galeria")
                )
                Tab(
                    selected = pagerState.currentPage == 2,
                    onClick = { pagerScope.launch { pagerState.animateScrollToPage(2) } },
                    text = { Text("Historial") },
                    modifier = Modifier.testTag("tab_historial")
                )
            }

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            } else {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    when (page) {
                        0 -> if (uiState.exerciseType == ExerciseType.MOBILITY) {
                            MobilityTab(
                                uiState = uiState,
                                onSelectMovement = viewModel::selectMobilityMovement,
                                onDone = viewModel::completeMobility,
                            )
                        } else if (uiState.exerciseType == ExerciseType.CARDIO) {
                            CardioTab(
                                uiState = uiState,
                                onOpenNotes = onOpenNotes,
                                onStart = viewModel::startCardioTimer,
                                onPause = viewModel::pauseCardioTimer,
                                onResume = viewModel::resumeCardioTimer,
                                onStop = viewModel::stopCardioTimer,
                                onDistanceChange = viewModel::onDistanceInputChanged,
                                onHeartRateChange = viewModel::onHeartRateInputChanged,
                                onCaloriesChange = viewModel::onCaloriesInputChanged,
                                onCompleteSession = viewModel::completeCardioSession,
                            )
                        } else {
                            TrainingTab(
                                uiState = uiState,
                                onOpenNotes = onOpenNotes,
                                onEffectiveWeightInputChange = viewModel::onEffectiveWeightInputChanged,
                                onEffectiveWeightFocusChange = viewModel::onEffectiveWeightFocusChanged,
                                onStageWeightInputChange = viewModel::onStageWeightInputChanged,
                                onStageWeightFocusChange = viewModel::onStageWeightFocusChanged,
                                onIncrementReps = viewModel::incrementReps,
                                onDecrementReps = viewModel::decrementReps,
                                onRepsInputChange = viewModel::onRepsInputChanged,
                                onRepsFocusChange = viewModel::onRepsFocusChanged,
                                onRegisterSet = viewModel::registerSet,
                                onCompleteExercise = viewModel::completeExercise,
                                onChooseProgression = viewModel::chooseProgression,
                                onAddRest = { viewModel.addRestSeconds(BetweenExercisesRest.EXTEND_STEP_SECONDS) },
                                onNextExercise = viewModel::goToNextExercise,
                                onDiscardExerciseData = viewModel::discardExerciseData,
                            )
                        }

                        1 -> TechniqueTab(
                            exercise = uiState.exercise,
                            galleryItems = uiState.galleryItems,
                            onAddMedia = viewModel::addGalleryMedia,
                        )

                        else -> if (uiState.exerciseType == ExerciseType.MOBILITY) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("La movilidad no registra historial", style = MaterialTheme.typography.bodyLarge)
                            }
                        } else if (uiState.exerciseType == ExerciseType.CARDIO) {
                            CardioHistoryTab(sessions = uiState.cardioSessions)
                        } else {
                            HistoryTab(summaries = uiState.historySummaries)
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(uiState.autoAdvanceToExerciseId) {
        val target = uiState.autoAdvanceToExerciseId ?: return@LaunchedEffect
        viewModel.consumeAutoAdvance()
        onNextExercise(target)
    }

    if ((uiState.needsWeightPrompt || showWeightSheet) && !uiState.isLoading &&
        uiState.exerciseType == ExerciseType.STRENGTH && uiState.hasWarmupOrApproach
    ) {
        WeightPromptSheet(
            exerciseName = uiState.exercise?.name.orEmpty(),
            // Abierto a mano: el peso actual; automático tras "subir": el anterior + un paso.
            initialKg = if (showWeightSheet) uiState.effectiveWeightKg else uiState.weightPromptSuggestionKg,
            onConfirm = { kg -> viewModel.confirmWeightPrompt(kg); showWeightSheet = false },
            onSkip = { viewModel.skipWeightPrompt(); showWeightSheet = false },
        )
    }

    if (showEditSetsSheet && uiState.exerciseType == ExerciseType.STRENGTH) {
        EditSetsSheet(
            sets = uiState.loggedSets,
            onSave = { edits -> viewModel.saveEditedSets(edits); showEditSetsSheet = false },
            onCancel = { showEditSetsSheet = false },
        )
    }

    if (showFinishRoutineDialog) {
        FinishRoutineDialog(
            onSave = {
                showFinishRoutineDialog = false
                viewModel.saveAndFinishRoutine()
                onRoutineFinished()
            },
            onDiscard = {
                showFinishRoutineDialog = false
                viewModel.discardAndFinishRoutine()
                onRoutineFinished()
            },
            onCancel = { showFinishRoutineDialog = false }
        )
    }
}

@Composable
private fun NextPreviousBar(
    previousExerciseId: String?,
    nextExerciseId: String?,
    onPreviousExercise: (String) -> Unit,
    onNextExercise: (String) -> Unit,
) {
    BottomAppBar {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(
                onClick = { previousExerciseId?.let(onPreviousExercise) },
                enabled = previousExerciseId != null,
                modifier = Modifier.testTag("previousExerciseButton")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Text(" Anterior")
            }
            OutlinedButton(
                onClick = { nextExerciseId?.let(onNextExercise) },
                enabled = nextExerciseId != null,
                modifier = Modifier.testTag("nextExerciseButton")
            ) {
                Text("Siguiente ")
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun TrainingTab(
    uiState: ActiveExerciseUiState,
    onOpenNotes: () -> Unit,
    onEffectiveWeightInputChange: (String) -> Unit,
    onEffectiveWeightFocusChange: (Boolean) -> Unit,
    onStageWeightInputChange: (String) -> Unit,
    onStageWeightFocusChange: (Boolean) -> Unit,
    onIncrementReps: () -> Unit,
    onDecrementReps: () -> Unit,
    onRepsInputChange: (String) -> Unit,
    onRepsFocusChange: (Boolean) -> Unit,
    onRegisterSet: () -> Unit,
    onCompleteExercise: () -> Unit,
    onChooseProgression: (ProgressionDecision) -> Unit,
    onAddRest: () -> Unit,
    onNextExercise: () -> Unit,
    onDiscardExerciseData: () -> Unit,
) {
    val exercise = uiState.exercise
    var showDiscardConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (exercise != null) {
            Text(
                text = listOf(exercise.muscleGroup, exercise.equipment).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ExerciseTargetInfo(plannedExercise = uiState.plannedExercise, previousSession = uiState.previousSession)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("phaseIndicator"),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            uiState.phases.forEach { phase ->
                Text(text = phaseLabel(phase), modifier = Modifier.testTag("phase_${phase.type}"))
            }
        }

        // Límite: 3 cifras enteras y 1 decimal (el peso se muestra con 1 decimal en la app).
        NumericTextField(
            text = uiState.effectiveWeightInput,
            onTextChange = onEffectiveWeightInputChange,
            label = "Peso efectivo (kg)",
            maxIntDigits = 3,
            maxDecimals = 1,
            modifier = Modifier
                .testTag("effectiveWeightField")
                .onFocusChanged { onEffectiveWeightFocusChange(it.isFocused) }
        )
        uiState.lastLoggedWeightKg?.let { lastWeight ->
            Text(
                text = "Última vez: ${formatWeight(lastWeight)} kg",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("lastLoggedWeightLabel")
            )
        }

        if (uiState.hasLoggedDataToday) {
            OutlinedButton(
                onClick = { showDiscardConfirm = true },
                modifier = Modifier.testTag("discardExerciseDataButton")
            ) {
                Text("Descartar datos de hoy")
            }
        }

        if (uiState.isComplete) {
            Text(
                text = "¡Ejercicio completado!",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("exerciseCompleteLabel")
            )
            if (uiState.exerciseType == ExerciseType.STRENGTH) {
                ProgressionChooser(
                    chosen = uiState.progressionDecision,
                    suggested = uiState.suggestedDecision,
                    onChoose = onChooseProgression,
                )
            }
            uiState.completionCountdownSeconds?.let { remaining ->
                Text(
                    text = "Guardando y pasando al siguiente en ${remaining}s…",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag("completionCountdownLabel")
                )
            }
            if (uiState.betweenExercisesRestActive) {
                BetweenExercisesRestCard(
                    remainingSeconds = uiState.restRemainingSeconds,
                    finished = uiState.betweenExercisesRestFinished,
                    onAddRest = onAddRest,
                    onNextExercise = onNextExercise,
                )
            } else {
                Button(
                    onClick = onCompleteExercise,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("completeExerciseButton")
                ) {
                    Text("Completar ejercicio")
                }
            }
        } else {
            uiState.currentSet?.let { current ->
                Text(
                    text = stageTitle(current),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("currentStageLabel")
                )

                if (!uiState.currentStageWeightIsEffective) {
                    // Límite: 3 cifras enteras y 1 decimal.
                    NumericTextField(
                        text = uiState.currentStageWeightInput,
                        onTextChange = onStageWeightInputChange,
                        label = "Peso sugerido (kg)",
                        maxIntDigits = 3,
                        maxDecimals = 1,
                        modifier = Modifier
                            .testTag("stageWeightField")
                            .onFocusChanged { onStageWeightFocusChange(it.isFocused) }
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Reps:")
                    FilledTonalIconButton(
                        onClick = onDecrementReps,
                        modifier = Modifier.size(56.dp).testTag("repsMinusButton"),
                    ) { Icon(Icons.Filled.Remove, contentDescription = "Una repetición menos") }
                    // Límite: 2 cifras (0-99 repeticiones).
                    NumericTextField(
                        text = uiState.currentRepsInput,
                        onTextChange = onRepsInputChange,
                        label = null,
                        maxIntDigits = 2,
                        maxDecimals = 0,
                        modifier = Modifier
                            .width(72.dp)
                            .testTag("repsValue")
                            .onFocusChanged { onRepsFocusChange(it.isFocused) }
                    )
                    FilledTonalIconButton(
                        onClick = onIncrementReps,
                        modifier = Modifier.size(56.dp).testTag("repsPlusButton"),
                    ) { Icon(Icons.Filled.Add, contentDescription = "Una repetición más") }
                }

                Button(
                    onClick = onRegisterSet,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("registerSetButton")
                ) {
                    Text("Registrar serie")
                }
            }
        }

        if (uiState.effectiveSetsTotal > 0) {
            Row(modifier = Modifier.testTag("effectiveSetsDots")) {
                repeat(uiState.effectiveSetsTotal) { index ->
                    Text(if (index < uiState.effectiveSetsDone) "● " else "○ ")
                }
            }
        }

        OutlinedButton(onClick = onOpenNotes, modifier = Modifier.testTag("notesButton")) {
            Text("Notas")
        }
    }

    if (showDiscardConfirm) {
        ConfirmDialog(
            title = "¿Descartar datos?",
            message = "Se borrará lo registrado hoy para este ejercicio. No se puede deshacer.",
            onConfirm = {
                showDiscardConfirm = false
                onDiscardExerciseData()
            },
            onCancel = { showDiscardConfirm = false }
        )
    }
}

/** Registro de una sesión continua de cardio: timer manual (iniciar/pausar/reanudar/detener, a
 * diferencia del descanso entre series que se auto-inicia) + entrada manual de distancia/ritmo
 * cardíaco/calorías — sin series ni fases como en [TrainingTab]. */
@Composable
private fun CardioTab(
    uiState: ActiveExerciseUiState,
    onOpenNotes: () -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onDistanceChange: (String) -> Unit,
    onHeartRateChange: (String) -> Unit,
    onCaloriesChange: (String) -> Unit,
    onCompleteSession: () -> Unit,
) {
    val exercise = uiState.exercise
    val cardio = uiState.cardioUiState ?: CardioUiState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (exercise != null) {
            Text(
                text = listOf(exercise.muscleGroup, exercise.equipment).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        uiState.plannedExercise?.cardioPhases?.takeIf { it.isNotEmpty() }?.let { phases ->
            Column(modifier = Modifier.testTag("cardioPhases")) {
                Text("Fases del bloque", style = MaterialTheme.typography.titleSmall)
                phases.forEach { Text("• ${cardioPhaseLabel(it.phase)}: ${it.min} min · RPE ${it.rpe}") }
            }
        }

        val display = cardio.display
        if (display == null) {
            // Cardio libre (cinta libre, caminata): cronómetro simple ascendente; el recordatorio de
            // 10 min lo da el servicio.
            Text(
                text = formatSeconds(cardio.elapsedSeconds),
                style = MaterialTheme.typography.displayMedium,
                modifier = Modifier.testTag("cardioElapsedLabel")
            )
        } else {
            CardioPhaseCard(display)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when (cardio.timerState) {
                CardioTimerStatus.STOPPED -> Button(onClick = onStart, modifier = Modifier.testTag("cardioStartButton")) {
                    Text("Iniciar")
                }

                CardioTimerStatus.RUNNING -> {
                    Button(onClick = onPause, modifier = Modifier.testTag("cardioPauseButton")) { Text("Pausar") }
                    OutlinedButton(onClick = onStop, modifier = Modifier.testTag("cardioStopButton")) { Text("Detener") }
                }

                CardioTimerStatus.PAUSED -> {
                    Button(onClick = onResume, modifier = Modifier.testTag("cardioResumeButton")) { Text("Reanudar") }
                    OutlinedButton(onClick = onStop, modifier = Modifier.testTag("cardioStopButton")) { Text("Detener") }
                }
            }
        }

        // Límite: 3 cifras enteras y 2 decimales (hasta 999.99 km).
        NumericTextField(
            text = cardio.distanceKmInput,
            onTextChange = onDistanceChange,
            label = "Distancia (km)",
            maxIntDigits = 3,
            maxDecimals = 2,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cardioDistanceField")
        )
        // Límite: 3 cifras (hasta 999 bpm), entero.
        NumericTextField(
            text = cardio.avgHeartRateInput,
            onTextChange = onHeartRateChange,
            label = "Ritmo cardíaco promedio (bpm)",
            maxIntDigits = 3,
            maxDecimals = 0,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cardioHeartRateField")
        )
        // Límite: 4 cifras (hasta 9999 kcal), entero.
        NumericTextField(
            text = cardio.caloriesInput,
            onTextChange = onCaloriesChange,
            label = "Calorías",
            maxIntDigits = 4,
            maxDecimals = 0,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cardioCaloriesField")
        )

        Button(
            onClick = onCompleteSession,
            enabled = cardio.canComplete,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("completeCardioSessionButton")
        ) {
            Text("Registrar sesión")
        }

        OutlinedButton(onClick = onOpenNotes, modifier = Modifier.testTag("notesButton")) {
            Text("Notas")
        }
    }
}

@Composable
private fun HistoryTab(summaries: List<ExerciseHistorySummary>) {
    if (summaries.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Sin historial todavía", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("historyList"),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
    ) {
        items(summaries, key = { it.exerciseId }) { summary ->
            HistorySummaryCard(summary)
            Row(modifier = Modifier.padding(vertical = 12.dp)) { HorizontalDivider() }
        }
    }
}

/** Lista cruda de sesiones de cardio pasadas, sin analítica agregada (sin promedios/tendencias —
 * ver alcance excluido en el plan). */
@Composable
private fun CardioHistoryTab(sessions: List<CardioSession>) {
    if (sessions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Sin sesiones de cardio todavía", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cardioHistoryList"),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
    ) {
        items(sessions, key = { it.id }) { session ->
            CardioSessionRow(session)
            Row(modifier = Modifier.padding(vertical = 12.dp)) { HorizontalDivider() }
        }
    }
}

@Composable
private fun CardioSessionRow(session: CardioSession) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cardioSession_${session.id}"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = "${session.date} · ${formatSeconds(session.durationSeconds)}", style = MaterialTheme.typography.titleMedium)
        Text(
            text = listOfNotNull(
                session.distanceKm?.let { "${formatWeight(it)} km" },
                session.avgHeartRate?.let { "$it bpm" },
                session.calories?.let { "$it kcal" },
            ).ifEmpty { listOf("Sin datos adicionales") }.joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun HistorySummaryCard(summary: ExerciseHistorySummary) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("historySummary_${summary.exerciseId}"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = summary.exerciseName, style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Máximo: ${summary.maxWeightKg?.let { formatWeight(it) } ?: "-"} kg · Volumen total: ${formatWeight(summary.totalVolumeKg)} kg",
            style = MaterialTheme.typography.bodyMedium,
        )
        summary.recentSessions.forEach { session -> HistorySessionRow(session, note = summary.notesByDate[session.date]) }
        if (summary.recentSessions.isEmpty()) {
            Text("Sin series registradas", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun HistorySessionRow(session: HistorySession, note: String?) {
    Column {
        Text(
            text = "${session.date} · ${session.setCount} series · ${formatWeight(session.volumeKg)} kg",
            style = MaterialTheme.typography.bodySmall,
        )
        if (!note.isNullOrBlank()) {
            Text(
                text = "📝 $note",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("historySessionNote_${session.date}")
            )
        }
    }
}

private fun stageTitle(set: PlannedSet): String = when (set.type) {
    SetType.WARMUP -> "Calentamiento"
    SetType.APPROACH -> "Serie ${set.stageNumber} de ${set.totalInType} (aproximación)"
    SetType.EFFECTIVE -> "Serie ${set.stageNumber} de ${set.totalInType} (efectiva)"
}

private fun phaseLabel(phase: PhaseStatus): String {
    val name = when (phase.type) {
        SetType.WARMUP -> "Calentamiento"
        SetType.APPROACH -> "Aprox."
        SetType.EFFECTIVE -> "Efectiva"
    }
    val marker = when (phase.state) {
        PhaseState.DONE -> "✓"
        PhaseState.ACTIVE -> "▶"
        PhaseState.PENDING -> "○"
    }
    return "$name $marker"
}

/** Descanso entre ejercicios: cuenta regresiva, "+30 s" y "Siguiente ejercicio" (resaltado al
 * llegar a 0; nunca avanza solo). */
@Composable
private fun BetweenExercisesRestCard(
    remainingSeconds: Int?,
    finished: Boolean,
    onAddRest: () -> Unit,
    onNextExercise: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("betweenExercisesRest")) {
        Text(
            text = when {
                remainingSeconds != null -> "⏱ Descanso entre ejercicios: ${formatSeconds(remainingSeconds)}"
                finished -> "¡Descanso terminado! Cuando quieras, sigue con el próximo ejercicio."
                else -> "Descanso entre ejercicios"
            },
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.testTag("betweenExercisesRestLabel"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onAddRest, modifier = Modifier.weight(1f).testTag("addRestButton")) {
                Text("+30 s")
            }
            val nextModifier = Modifier.weight(2f).testTag("nextExerciseButton")
            if (finished) {
                Button(onClick = onNextExercise, modifier = nextModifier) { Text("Siguiente ejercicio") }
            } else {
                FilledTonalButton(onClick = onNextExercise, modifier = nextModifier) { Text("Siguiente ejercicio") }
            }
        }
    }
}

/** "¿Qué hacemos con el peso la próxima vez?": subir abre el sheet de peso en la próxima sesión. */
@Composable
private fun ProgressionChooser(
    chosen: ProgressionDecision?,
    suggested: ProgressionDecision?,
    onChoose: (ProgressionDecision) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("progressionChooser")) {
        Text("¿Qué hacemos con el peso la próxima vez?", style = MaterialTheme.typography.titleSmall)
        if (suggested == ProgressionDecision.UP) {
            Text(
                "Llegaste al tope del rango en todas las series: te sugiero subir.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                Triple(ProgressionDecision.UP, "Subir", "progression_up"),
                Triple(ProgressionDecision.SAME, "Igual", "progression_same"),
                Triple(ProgressionDecision.DOWN, "Bajar", "progression_down"),
            ).forEach { (decision, label, tag) ->
                val selected = chosen == decision
                val modifier = Modifier.weight(1f).testTag(tag)
                if (selected) {
                    Button(onClick = { onChoose(decision) }, modifier = modifier) { Text(label) }
                } else {
                    OutlinedButton(onClick = { onChoose(decision) }, modifier = modifier) { Text(label) }
                }
            }
        }
    }
}

/** Tarjeta del cardio con fases: nombre y color de la fase, cuenta regresiva de la fase, barra de
 * avance y total del bloque. Los colores salen de [CardioPhaseDisplays.colors] (claro/oscuro). */
@Composable
private fun CardioPhaseCard(display: CardioPhaseDisplay) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val palette = CardioPhaseDisplays.colors(display.tone, dark)
    val accent = Color(palette.accent)
    Card(
        modifier = Modifier.fillMaxWidth().testTag("cardioCurrentPhase"),
        colors = CardDefaults.cardColors(containerColor = Color(palette.container)),
        border = BorderStroke(2.dp, accent),
    ) {
        Column(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (display.stageLabel != null) {
                Text(
                    display.stageLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("cardioPhaseIndex"),
                )
                CardioStageStrip(display, dark, accent)
            }
            Text(
                display.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                modifier = Modifier.testTag("cardioPhaseName"),
            )
            Text(
                display.hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = if (display.finished) Modifier.testTag("cardioBlockFinished") else Modifier,
            )
            Text(
                display.clockLabel,
                style = MaterialTheme.typography.displayLarge,
                color = accent,
                modifier = Modifier.testTag("cardioElapsedLabel"),
            )
            LinearProgressIndicator(
                progress = { display.progress },
                color = accent,
                trackColor = accent.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth().height(10.dp).testTag("cardioPhaseProgress"),
            )
            Text(
                display.blockLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("cardioPhaseRemaining"),
            )
            display.nextLabel?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("cardioNextPhase"),
                )
            }
        }
    }
}

/** Tira de segmentos iguales (uno por fase) con el tono de cada fase: completas sólidas con check,
 * la actual más alta y con borde, las futuras desvaídas. */
@Composable
private fun CardioStageStrip(display: CardioPhaseDisplay, dark: Boolean, border: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .testTag("cardioPhaseStrip")
            .semantics(mergeDescendants = true) { contentDescription = display.stageDescription.orEmpty() },
    ) {
        display.stages.forEach { stage ->
            val color = Color(CardioPhaseDisplays.colors(stage.tone, dark).accent)
            val shape = RoundedCornerShape(4.dp)
            val base = Modifier.weight(1f)
            when (stage.state) {
                CardioStageState.COMPLETED -> Box(
                    base.height(12.dp).clip(shape).background(color.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(10.dp), tint = Color.White) }
                CardioStageState.CURRENT -> Box(
                    base.height(20.dp).clip(shape).background(color).border(2.dp, MaterialTheme.colorScheme.onSurface, shape),
                )
                CardioStageState.FUTURE -> Box(base.height(12.dp).clip(shape).background(color.copy(alpha = 0.22f)))
            }
        }
    }
}

private fun cardioPhaseLabel(phase: String): String = when (phase) {
    "warmup" -> "Calentamiento"
    "easy" -> "Ritmo suave"
    "high" -> "Exigente"
    "recovery" -> "Recuperación"
    else -> phase
}

private fun formatWeight(kg: Double): String = "%.1f".format(kg)

private fun formatSeconds(seconds: Int): String = "%02d:%02d".format(seconds / 60, seconds % 60)

/** Contador del descanso en curso con sus controles (+30 s y saltar). */
@Composable
private fun RestTimerBanner(
    remainingSeconds: Int,
    onAddRest: () -> Unit,
    onSkipRest: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Text(
            text = "⏱ Descanso: ${formatSeconds(remainingSeconds)}",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).testTag("restTimerLabel"),
        )
        TextButton(onClick = onAddRest, modifier = Modifier.testTag("bannerAddRestButton")) { Text("+30 s") }
        TextButton(onClick = onSkipRest, modifier = Modifier.testTag("skipRestButton")) { Text("Saltar") }
    }
}
