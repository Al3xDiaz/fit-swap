package com.example.fitswap.ui.screens.activeworkout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Bloque de movilidad dinámica como UN solo paso de la sesión (entre el cardio de calentamiento y
 * la fuerza): un stepper de GIF con flechas superpuestas a los costados (el GIF no se modifica),
 * indicador "n de N" y, debajo, nombre, dosis e indicaciones del movimiento actual. No pide peso
 * ni registra series, historial, progresión ni descanso.
 *
 * "Hecho" está siempre visible (no obliga a recorrer todos los movimientos) y "Saltar" hace lo
 * mismo: nada de la movilidad se persiste, así que saltar y terminar son equivalentes; por eso es
 * un texto secundario y no un segundo botón destacado.
 */
@Composable
internal fun MobilityTab(
    uiState: ActiveExerciseUiState,
    onSelectMovement: (Int) -> Unit,
    onDone: () -> Unit,
) {
    val movements = uiState.mobilityMovements
    val index = uiState.mobilityIndex.coerceIn(0, (movements.size - 1).coerceAtLeast(0))
    val current = movements.getOrNull(index)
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
        if (current != null) {
            Box(modifier = Modifier.fillMaxWidth().testTag("mobilityStepper")) {
                key(current.routineExerciseId) {
                    ExerciseDemo(current.exercise, modifier = Modifier.fillMaxWidth())
                }
                if (index > 0) {
                    StepArrow(
                        forward = false,
                        onClick = { onSelectMovement(index - 1) },
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp),
                    )
                }
                if (index < movements.lastIndex) {
                    StepArrow(
                        forward = true,
                        onClick = { onSelectMovement(index + 1) },
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
                    )
                }
            }
            Text(
                text = "${index + 1} de ${movements.size}",
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().testTag("mobilityPosition"),
            )
            Text(
                text = current.exercise.name,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.testTag("mobilityName"),
            )
            current.dose.takeIf { it.isNotBlank() }?.let { dose ->
                Text(
                    text = "Dosis: $dose",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("mobilityDose"),
                )
            }
            current.exercise.notes?.takeIf { it.isNotBlank() }?.let {
                Text(text = it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("mobilityNotes"))
            }
        }
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().testTag("mobilityDoneButton")) {
            Text("Hecho")
        }
        TextButton(onClick = onDone, modifier = Modifier.fillMaxWidth().testTag("mobilitySkipButton")) {
            Text("Saltar")
        }
    }
}

/** Flecha anterior/siguiente con fondo semitransparente, superpuesta al GIF. */
@Composable
private fun StepArrow(forward: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag(if (forward) "mobilityNext" else "mobilityPrevious"),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = Color.Black.copy(alpha = 0.45f),
            contentColor = Color.White,
        ),
    ) {
        Icon(
            imageVector = if (forward) Icons.AutoMirrored.Filled.ArrowForward else Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = if (forward) "Movimiento siguiente" else "Movimiento anterior",
        )
    }
}
