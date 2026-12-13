package com.example.fitswap.ui.screens.measurements

import com.example.fitswap.ui.components.NumericTextField
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.fitswap.domain.model.MeasurementField
import com.example.fitswap.ui.common.AppTopBar
import com.example.fitswap.ui.common.BackNavigationIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AddBodyMeasurementScreen(
    onClose: () -> Unit,
    onOpenGuide: () -> Unit,
    viewModel: AddBodyMeasurementViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            AppTopBar(
                title = "Nueva medición",
                navigationIcon = { BackNavigationIcon(onBack = onClose) },
                actions = {
                    IconButton(onClick = onOpenGuide, modifier = Modifier.testTag("measurementGuideButton")) {
                        Icon(Icons.Filled.Info, contentDescription = "Cómo medir")
                    }
                }
            )
        }
    ) { innerPadding ->
        when (uiState.step) {
            AddMeasurementStep.SELECT_FIELDS -> FieldSelectionStep(
                modifier = Modifier.padding(innerPadding),
                selectedFields = uiState.selectedFields,
                onToggleField = viewModel::toggleField,
                onNext = viewModel::goToForm,
            )
            AddMeasurementStep.FORM -> MeasurementFormStep(
                modifier = Modifier.padding(innerPadding),
                uiState = uiState,
                viewModel = viewModel,
                onBack = viewModel::goBackToFieldSelection,
                onSave = {
                    scope.launch {
                        val saved = viewModel.save()
                        // `save()` termina tras varias escrituras a Room — forzar Main explícito
                        // para el callback de navegación en vez de asumir que la corrutina
                        // resume ahí (Room puede resumir en su propio executor de background).
                        if (saved) withContext(Dispatchers.Main) { onClose() }
                    }
                },
            )
        }
    }
}

/** Primer paso del stepper: elegir qué circunferencias se van a medir hoy, antes de mostrar sus
 * campos — el peso no aparece acá porque siempre se pide, en el paso siguiente. */
@Composable
private fun FieldSelectionStep(
    modifier: Modifier = Modifier,
    selectedFields: Set<MeasurementField>,
    onToggleField: (MeasurementField) -> Unit,
    onNext: () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("¿Qué medidas vas a registrar hoy?", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "El peso siempre se pide. Elegí además qué circunferencias vas a medir esta vez.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        MeasurementField.entries.forEach { field ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleField(field) }
                    .testTag("fieldOption_${field.tag}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = field in selectedFields, onCheckedChange = { onToggleField(field) })
                Text(field.label)
            }
        }
        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .testTag("nextStepButton")
        ) {
            Text("Siguiente")
        }
    }
}

/** Segundo paso: peso (siempre) + un campo por cada circunferencia elegida en el paso anterior. */
@Composable
private fun MeasurementFormStep(
    modifier: Modifier = Modifier,
    uiState: AddBodyMeasurementUiState,
    viewModel: AddBodyMeasurementViewModel,
    onBack: () -> Unit,
    onSave: () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Medición de hoy", style = MaterialTheme.typography.titleMedium)
        // Límites: peso (kg) y circunferencias (cm) con 3 cifras enteras y 1 decimal.
        NumericTextField(
            text = uiState.weightKg,
            onTextChange = viewModel::onWeightChanged,
            label = "Peso (kg)",
            maxIntDigits = 3,
            maxDecimals = 1,
            modifier = Modifier.testTag("weightField")
        )

        uiState.selectedFields.forEach { field ->
            when (field) {
                MeasurementField.NECK -> NumericTextField(
                    text = uiState.neckCm,
                    onTextChange = viewModel::onNeckChanged,
                    label = "Cuello (cm)",
                    maxIntDigits = 3,
                    maxDecimals = 1,
                    modifier = Modifier.testTag("neckField")
                )
                MeasurementField.WAIST -> NumericTextField(
                    text = uiState.waistCm,
                    onTextChange = viewModel::onWaistChanged,
                    label = "Cintura (cm)",
                    maxIntDigits = 3,
                    maxDecimals = 1,
                    modifier = Modifier.testTag("waistField")
                )
                MeasurementField.HIP -> NumericTextField(
                    text = uiState.hipCm,
                    onTextChange = viewModel::onHipChanged,
                    label = "Cadera (cm)",
                    maxIntDigits = 3,
                    maxDecimals = 1,
                    modifier = Modifier.testTag("hipField")
                )
                MeasurementField.CHEST -> NumericTextField(
                    text = uiState.chestCm,
                    onTextChange = viewModel::onChestChanged,
                    label = "Pecho (cm)",
                    maxIntDigits = 3,
                    maxDecimals = 1,
                    modifier = Modifier.testTag("chestField")
                )
                MeasurementField.ARM -> NumericTextField(
                    text = uiState.armCm,
                    onTextChange = viewModel::onArmChanged,
                    label = "Brazo (cm)",
                    maxIntDigits = 3,
                    maxDecimals = 1,
                    modifier = Modifier.testTag("armField")
                )
                MeasurementField.LEG -> NumericTextField(
                    text = uiState.legCm,
                    onTextChange = viewModel::onLegChanged,
                    label = "Pierna (cm)",
                    maxIntDigits = 3,
                    maxDecimals = 1,
                    modifier = Modifier.testTag("legField")
                )
                MeasurementField.CALF -> NumericTextField(
                    text = uiState.calfCm,
                    onTextChange = viewModel::onCalfChanged,
                    label = "Pantorrilla (cm)",
                    maxIntDigits = 3,
                    maxDecimals = 1,
                    modifier = Modifier.testTag("calfField")
                )
                MeasurementField.GLUTE -> NumericTextField(
                    text = uiState.gluteCm,
                    onTextChange = viewModel::onGluteChanged,
                    label = "Glúteo (cm)",
                    maxIntDigits = 3,
                    maxDecimals = 1,
                    modifier = Modifier.testTag("gluteField")
                )
                MeasurementField.FOREARM -> NumericTextField(
                    text = uiState.forearmCm,
                    onTextChange = viewModel::onForearmChanged,
                    label = "Antebrazo (cm)",
                    maxIntDigits = 3,
                    maxDecimals = 1,
                    modifier = Modifier.testTag("forearmField")
                )
                MeasurementField.SHOULDER -> NumericTextField(
                    text = uiState.shoulderCm,
                    onTextChange = viewModel::onShoulderChanged,
                    label = "Hombro (cm)",
                    maxIntDigits = 3,
                    maxDecimals = 1,
                    modifier = Modifier.testTag("shoulderField")
                )
                MeasurementField.WRIST -> NumericTextField(
                    text = uiState.wristCm,
                    onTextChange = viewModel::onWristChanged,
                    label = "Muñeca (cm)",
                    maxIntDigits = 3,
                    maxDecimals = 1,
                    modifier = Modifier.testTag("wristField")
                )
            }
        }

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("backToFieldSelectionButton")
        ) {
            Text("Atrás")
        }

        Button(
            onClick = onSave,
            enabled = uiState.canSave,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("saveMeasurementButton")
        ) {
            Text("Guardar")
        }
    }
}
