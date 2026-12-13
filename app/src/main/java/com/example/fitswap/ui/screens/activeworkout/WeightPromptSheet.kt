package com.example.fitswap.ui.screens.activeworkout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.fitswap.domain.logic.SetPlanner

/**
 * Se abre al entrar a un ejercicio de fuerza sin historial propio ni de sustitutos, en vez de
 * asumir 1 kg en silencio. Pide el **peso de trabajo** (el de las series efectivas): de ahí se
 * derivan, redondeados a 2,5 kg, el calentamiento y la aproximación, y al cambiarlo después se
 * recalculan solos los que aún no se hicieron. No es bloqueante: se puede omitir o descartar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeightPromptSheet(
    exerciseName: String,
    initialKg: Double?,
    onConfirm: (Double) -> Unit,
    onSkip: () -> Unit,
) {
    var text by remember(initialKg) { mutableStateOf(initialKg?.let(::format) ?: "") }
    val focus = remember { FocusRequester() }
    val value = text.replace(',', '.').toDoubleOrNull()
    val step = SetPlanner.WEIGHT_STEP_KG
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    ModalBottomSheet(onDismissRequest = onSkip, modifier = Modifier.testTag("weightPromptSheet")) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("¿Con qué peso vas a trabajar?", style = MaterialTheme.typography.titleLarge)
            Text(
                (if (initialKg == null) "$exerciseName todavía no tiene peso registrado. " else "$exerciseName: ") +
                    "escribe el peso de tus series efectivas; el calentamiento y la aproximación se " +
                    "calculan a partir de él.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalIconButton(
                    onClick = { text = format(((value ?: 0.0) - step).coerceAtLeast(0.0)) },
                    modifier = Modifier.size(56.dp),
                ) { Icon(Icons.Filled.Remove, contentDescription = "Restar 2,5 kg") }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Peso de trabajo (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).focusRequester(focus).testTag("weightPromptField"),
                )
                FilledTonalIconButton(
                    onClick = { text = format((value ?: 0.0) + step) },
                    modifier = Modifier.size(56.dp),
                ) { Icon(Icons.Filled.Add, contentDescription = "Sumar 2,5 kg") }
            }
            Button(
                onClick = { value?.let(onConfirm) },
                enabled = value != null && value > 0.0,
                modifier = Modifier.fillMaxWidth().testTag("weightPromptConfirm"),
            ) { Text("Usar este peso") }
            TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth().testTag("weightPromptSkip")) {
                Text("Omitir por ahora")
            }
        }
    }
}

private fun format(kg: Double): String = if (kg % 1.0 == 0.0) "%.0f".format(kg) else "%.1f".format(kg)
