package com.example.fitswap.ui.screens.activeworkout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Ejercicio de movilidad dinámica (bloque opcional tras el calentamiento en remo): demostración
 * (GIF), indicaciones, dosis como texto y dos botones — "Hecho" (siguiente) y "Saltar movilidad"
 * (hasta el primer ejercicio de fuerza). No pide peso ni registra series, historial o descanso.
 */
@Composable
internal fun MobilityTab(
    uiState: ActiveExerciseUiState,
    onDone: () -> Unit,
    onSkipBlock: () -> Unit,
) {
    val exercise = uiState.exercise
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Movilidad · opcional",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (exercise != null) {
            ExerciseDemo(exercise, modifier = Modifier.fillMaxWidth())
            exercise.notes?.takeIf { it.isNotBlank() }?.let {
                Text(text = it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("mobilityNotes"))
            }
        }
        uiState.plannedExercise?.effectiveRepsLabel?.takeIf { it.isNotBlank() }?.let { dose ->
            Text(
                text = "Dosis: $dose",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("mobilityDose"),
            )
        }
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().testTag("mobilityDoneButton")) {
            Text("Hecho")
        }
        OutlinedButton(onClick = onSkipBlock, modifier = Modifier.fillMaxWidth().testTag("mobilitySkipButton")) {
            Text("Saltar movilidad")
        }
    }
}
