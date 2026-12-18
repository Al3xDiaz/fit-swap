package com.example.fitswap.ui.screens.activeworkout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fitswap.domain.logic.CardioPhaseDisplay
import com.example.fitswap.domain.logic.CardioPhaseDisplays
import com.example.fitswap.domain.logic.CardioPhasePlanner
import com.example.fitswap.domain.logic.CardioStageRow
import com.example.fitswap.domain.logic.CardioStageState
import com.example.fitswap.domain.model.CardioPhase
import com.example.fitswap.timer.CardioTimerStatus
import com.example.fitswap.ui.components.NumericTextField
import com.example.fitswap.ui.theme.FitSwapTheme

/** Filas del resumen de etapas para el layout horizontal; vacío sin fases (caminata, cardio libre). */
internal fun landscapeStageRows(uiState: ActiveExerciseUiState): List<CardioStageRow> {
    val phases = uiState.plannedExercise?.cardioPhases.orEmpty()
    val display = uiState.cardioUiState?.display ?: return emptyList()
    return CardioPhaseDisplays.stageRows(phases, display.phaseIndex - 1, display.finished)
}

/** Botones Iniciar / Pausar / Reanudar / Detener / Cancelar según el estado del timer. */
@Composable
internal fun CardioControls(
    state: CardioTimerStatus,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onCancelGrace: () -> Unit,
    modifier: Modifier = Modifier,
    buttonModifier: Modifier = Modifier,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        when (state) {
            CardioTimerStatus.STOPPED -> Button(onClick = onStart, modifier = buttonModifier.testTag("cardioStartButton")) {
                Text("Iniciar")
            }

            CardioTimerStatus.GRACE -> OutlinedButton(
                onClick = onCancelGrace,
                modifier = buttonModifier.testTag("cardioGraceCancel"),
            ) { Text("Cancelar") }

            CardioTimerStatus.RUNNING -> {
                Button(onClick = onPause, modifier = buttonModifier.testTag("cardioPauseButton")) { Text("Pausar") }
                OutlinedButton(onClick = onStop, modifier = buttonModifier.testTag("cardioStopButton")) { Text("Detener") }
            }

            CardioTimerStatus.PAUSED -> {
                Button(onClick = onResume, modifier = buttonModifier.testTag("cardioResumeButton")) { Text("Reanudar") }
                OutlinedButton(onClick = onStop, modifier = buttonModifier.testTag("cardioStopButton")) { Text("Detener") }
            }
        }
    }
}

/** Campos manuales de distancia, pulso y calorías (compartidos por la pestaña vertical y el sheet horizontal). */
@Composable
internal fun CardioDataFields(
    cardio: CardioUiState,
    onDistanceChange: (String) -> Unit,
    onHeartRateChange: (String) -> Unit,
    onCaloriesChange: (String) -> Unit,
) {
    // Límite: 3 cifras enteras y 2 decimales (hasta 999.99 km).
    NumericTextField(
        text = cardio.distanceKmInput,
        onTextChange = onDistanceChange,
        label = "Distancia (km)",
        maxIntDigits = 3,
        maxDecimals = 2,
        modifier = Modifier.fillMaxWidth().testTag("cardioDistanceField"),
    )
    // Límite: 3 cifras (hasta 999 bpm), entero.
    NumericTextField(
        text = cardio.avgHeartRateInput,
        onTextChange = onHeartRateChange,
        label = "Ritmo cardíaco promedio (bpm)",
        maxIntDigits = 3,
        maxDecimals = 0,
        modifier = Modifier.fillMaxWidth().testTag("cardioHeartRateField"),
    )
    // Límite: 4 cifras (hasta 9999 kcal), entero.
    NumericTextField(
        text = cardio.caloriesInput,
        onTextChange = onCaloriesChange,
        label = "Calorías",
        maxIntDigits = 4,
        maxDecimals = 0,
        modifier = Modifier.fillMaxWidth().testTag("cardioCaloriesField"),
    )
}

/** Bottom sheet del modo horizontal con los datos manuales, "Registrar sesión" y "Notas". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CardioDataSheet(
    cardio: CardioUiState,
    onDismiss: () -> Unit,
    onOpenNotes: () -> Unit,
    onDistanceChange: (String) -> Unit,
    onHeartRateChange: (String) -> Unit,
    onCaloriesChange: (String) -> Unit,
    onCompleteSession: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("cardioDataSheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Datos de la sesión", style = MaterialTheme.typography.titleMedium)
            CardioDataFields(cardio, onDistanceChange, onHeartRateChange, onCaloriesChange)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onCompleteSession,
                    enabled = cardio.canComplete,
                    modifier = Modifier.weight(1f).testTag("completeCardioSessionButton"),
                ) { Text("Registrar sesión") }
                OutlinedButton(
                    onClick = { onDismiss(); onOpenNotes() },
                    modifier = Modifier.testTag("notesButton"),
                ) { Text("Notas") }
            }
        }
    }
}

/**
 * Cardio en horizontal: el cronómetro manda. Con varias fases, dos paneles (cronómetro de la fase a la
 * izquierda, resumen de etapas a la derecha); sin fases o con un solo bloque, cronómetro enorme.
 * Los datos manuales viven detrás del botón "Datos".
 */
@Composable
fun CardioLandscapeLayout(
    exerciseName: String,
    cardio: CardioUiState,
    stageRows: List<CardioStageRow>,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onCancelGrace: () -> Unit,
    onOpenData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val display = cardio.display
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("cardioLandscape"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                exerciseName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = onOpenData, modifier = Modifier.testTag("cardioLandscapeDataButton")) {
                Text("Datos")
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            val showSummary = cardio.timerState != CardioTimerStatus.GRACE && display != null && stageRows.size > 1
            Box(
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("cardioLandscapeTimer"),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    cardio.timerState == CardioTimerStatus.GRACE -> LandscapeGrace(cardio.graceSecondsRemaining)
                    display == null -> LandscapeFreeClock(cardio.elapsedSeconds)
                    else -> LandscapePhaseClock(display, big = !showSummary)
                }
            }
            if (showSummary) {
                CardioStageSummary(
                    rows = stageRows,
                    nextLabel = display?.nextLabel,
                    modifier = Modifier.weight(1f).fillMaxHeight().testTag("cardioLandscapeSummary"),
                )
            }
        }

        CardioControls(
            state = cardio.timerState,
            onStart = onStart,
            onPause = onPause,
            onResume = onResume,
            onStop = onStop,
            onCancelGrace = onCancelGrace,
            modifier = Modifier.fillMaxWidth(),
            buttonModifier = Modifier.weight(1f).height(52.dp),
        )
    }
}

@Composable
private fun LandscapeGrace(secondsRemaining: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Prepárate, empieza en", style = MaterialTheme.typography.titleMedium)
        Text(
            text = secondsRemaining.toString(),
            fontSize = 120.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag("cardioGraceCountdown"),
        )
    }
}

@Composable
private fun LandscapeFreeClock(elapsedSeconds: Int) {
    Text(
        text = "%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60),
        fontSize = 112.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier = Modifier.testTag("cardioElapsedLabel"),
    )
}

/** Cronómetro de la fase (o del bloque único si [big]): nombre, "Fase n de N", reloj, barra y total. */
@Composable
private fun LandscapePhaseClock(display: CardioPhaseDisplay, big: Boolean) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accent = Color(CardioPhaseDisplays.colors(display.tone, dark).accent)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
    ) {
        Text(
            display.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.testTag("cardioPhaseName"),
        )
        display.stageLabel?.let {
            Text(it, style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("cardioPhaseIndex"))
        }
        Text(
            display.clockLabel,
            fontSize = if (big) 112.sp else 80.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            modifier = Modifier.testTag("cardioElapsedLabel"),
        )
        if (display.finished) {
            Text(
                display.hint,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("cardioBlockFinished"),
            )
        }
        LinearProgressIndicator(
            progress = { display.progress },
            color = accent,
            trackColor = accent.copy(alpha = 0.25f),
            modifier = Modifier.fillMaxWidth().height(12.dp).testTag("cardioPhaseProgress"),
        )
        Text(
            display.blockLabel,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("cardioPhaseRemaining"),
        )
    }
}

/** Resumen de todas las fases: completadas con check, la actual resaltada y las futuras atenuadas. */
@Composable
private fun CardioStageSummary(rows: List<CardioStageRow>, nextLabel: String?, modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier.verticalScroll(rememberScrollState()),
    ) {
        rows.forEachIndexed { i, row ->
            val palette = CardioPhaseDisplays.colors(row.tone, dark)
            val accent = Color(palette.accent)
            val current = row.state == CardioStageState.CURRENT
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (current) Color(palette.container) else MaterialTheme.colorScheme.surfaceVariant,
                ),
                border = if (current) BorderStroke(2.dp, accent) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (row.state == CardioStageState.FUTURE) 0.55f else 1f)
                    .semantics(mergeDescendants = true) { contentDescription = "Fase ${i + 1}: ${row.description}" }
                    .testTag("cardioLandscapeStage_$i"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                        if (row.state == CardioStageState.COMPLETED) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        } else {
                            Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = if (current) accent else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(
                        row.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                        color = if (current) accent else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        listOfNotNull(row.durationLabel, row.rpeLabel).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        nextLabel?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp).testTag("cardioNextPhase"),
            )
        }
    }
}

private val previewPhases = listOf(
    CardioPhase("easy", 5, 3), CardioPhase("high", 4, 8), CardioPhase("recovery", 3, 4),
    CardioPhase("high", 4, 8), CardioPhase("recovery", 3, 4),
)

private fun previewCardio(elapsed: Int, state: CardioTimerStatus = CardioTimerStatus.RUNNING, withPhases: Boolean = true) =
    CardioUiState(
        timerState = state,
        elapsedSeconds = elapsed,
        graceSecondsRemaining = if (state == CardioTimerStatus.GRACE) 4 else 0,
        display = if (withPhases) CardioPhaseDisplays.at(CardioPhasePlanner.buildSchedule(previewPhases), elapsed) else null,
    )

@Preview(widthDp = 800, heightDp = 360, showBackground = true)
@Composable
private fun CardioLandscapeIntervalsPreview() = FitSwapTheme {
    val cardio = previewCardio(8 * 60 + 20)
    val d = cardio.display!!
    CardioLandscapeLayout(
        "Intervalos en cinta", cardio, CardioPhaseDisplays.stageRows(previewPhases, d.phaseIndex - 1, d.finished),
        {}, {}, {}, {}, {}, {},
    )
}

@Preview(widthDp = 800, heightDp = 360, showBackground = true)
@Composable
private fun CardioLandscapeFreePreview() = FitSwapTheme {
    CardioLandscapeLayout("Caminata en cinta", previewCardio(754, withPhases = false), emptyList(), {}, {}, {}, {}, {}, {})
}

@Preview(widthDp = 800, heightDp = 360, showBackground = true)
@Composable
private fun CardioLandscapeGracePreview() = FitSwapTheme {
    CardioLandscapeLayout("Intervalos en cinta", previewCardio(0, CardioTimerStatus.GRACE), emptyList(), {}, {}, {}, {}, {}, {})
}
