package com.example.fitswap.ui.screens.activeworkout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.fitswap.domain.logic.EditableSet
import com.example.fitswap.domain.logic.LoggedSetEditing
import com.example.fitswap.domain.logic.SetEdit
import com.example.fitswap.domain.model.SetType
import com.example.fitswap.ui.components.NumericTextField

/** Valores en edición de una serie (nulo = campo vacío o inválido). */
private data class Draft(val reps: Double?, val weightKg: Double?)

/**
 * Corrige reps y peso de las series ya registradas hoy en este ejercicio. No agrega ni quita
 * series. "Guardar" aplica todo junto y se deshabilita si algún valor es inválido; "Cancelar"
 * (o cerrar el modal) descarta los cambios.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSetsSheet(
    sets: List<EditableSet>,
    onSave: (List<SetEdit>) -> Unit,
    onCancel: () -> Unit,
) {
    val drafts = remember { mutableStateMapOf<String, Draft>() }
    fun draftOf(set: EditableSet) = drafts[set.id] ?: Draft(set.reps.toDouble(), set.weightKg)
    val allValid = sets.all { set ->
        val d = draftOf(set)
        LoggedSetEditing.isValid(d.reps?.toInt(), d.weightKg)
    }

    ModalBottomSheet(onDismissRequest = onCancel, modifier = Modifier.testTag("editSetsSheet")) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Editar series registradas", style = MaterialTheme.typography.titleLarge)
            if (sets.isEmpty()) {
                Text(
                    "Aún no registraste series en este ejercicio",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag("editSetsEmpty"),
                )
            } else {
                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    sets.forEachIndexed { index, set ->
                        val draft = draftOf(set)
                        Text(
                            "${typeLabel(set.type)} ${set.number} · ${set.reps} reps · ${formatWeightLabel(set.weightKg)} kg",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            // Límite: 2 cifras (1-99 repeticiones).
                            NumericTextField(
                                value = draft.reps,
                                onValueChange = { drafts[set.id] = draftOf(set).copy(reps = it) },
                                label = "Reps",
                                maxIntDigits = 2,
                                maxDecimals = 0,
                                modifier = Modifier.weight(1f).testTag("editSetReps_$index"),
                            )
                            // Límite: 3 cifras enteras y 1 decimal.
                            NumericTextField(
                                value = draft.weightKg,
                                onValueChange = { drafts[set.id] = draftOf(set).copy(weightKg = it) },
                                label = "Peso (kg)",
                                maxIntDigits = 3,
                                maxDecimals = 1,
                                modifier = Modifier.weight(1f).testTag("editSetWeight_$index"),
                            )
                        }
                        if (index < sets.lastIndex) HorizontalDivider()
                    }
                }
                if (!allValid) {
                    Text(
                        "Revisa los valores: mínimo 1 repetición y un peso válido.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Button(
                onClick = {
                    onSave(sets.map { set ->
                        val d = draftOf(set)
                        SetEdit(set.id, d.reps!!.toInt(), d.weightKg!!)
                    })
                },
                enabled = sets.isNotEmpty() && allValid,
                modifier = Modifier.fillMaxWidth().testTag("editSetsSave"),
            ) { Text("Guardar") }
            TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().testTag("editSetsCancel")) {
                Text("Cancelar")
            }
        }
    }
}

private fun typeLabel(type: SetType): String = when (type) {
    SetType.WARMUP -> "Calentamiento"
    SetType.APPROACH -> "Aproximación"
    SetType.EFFECTIVE -> "Efectiva"
}

private fun formatWeightLabel(kg: Double): String = "%.1f".format(kg)
