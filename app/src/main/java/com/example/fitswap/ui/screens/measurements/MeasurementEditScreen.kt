package com.example.fitswap.ui.screens.measurements

import com.example.fitswap.ui.components.NumericTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.fitswap.ui.common.AppTopBar
import com.example.fitswap.ui.common.BackNavigationIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MeasurementEditScreen(
    onClose: () -> Unit,
    viewModel: MeasurementEditViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = { AppTopBar(title = "Editar medición", navigationIcon = { BackNavigationIcon(onBack = onClose) }) }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Límites: peso (kg) y circunferencias (cm) con 3 cifras enteras y 1 decimal.
            NumericTextField(
                text = uiState.weightKg,
                onTextChange = viewModel::onWeightChanged,
                label = "Peso (kg)",
                maxIntDigits = 3,
                maxDecimals = 1,
                modifier = Modifier.fillMaxWidth().testTag("editWeightField")
            )
            NumericTextField(
                text = uiState.neckCm,
                onTextChange = viewModel::onNeckChanged,
                label = "Cuello (cm, opcional)",
                maxIntDigits = 3,
                maxDecimals = 1,
                modifier = Modifier.fillMaxWidth().testTag("editNeckField")
            )
            NumericTextField(
                text = uiState.waistCm,
                onTextChange = viewModel::onWaistChanged,
                label = "Cintura (cm, opcional)",
                maxIntDigits = 3,
                maxDecimals = 1,
                modifier = Modifier.fillMaxWidth().testTag("editWaistField")
            )
            NumericTextField(
                text = uiState.hipCm,
                onTextChange = viewModel::onHipChanged,
                label = "Cadera (cm, opcional)",
                maxIntDigits = 3,
                maxDecimals = 1,
                modifier = Modifier.fillMaxWidth().testTag("editHipField")
            )
            NumericTextField(
                text = uiState.chestCm,
                onTextChange = viewModel::onChestChanged,
                label = "Pecho (cm, opcional)",
                maxIntDigits = 3,
                maxDecimals = 1,
                modifier = Modifier.fillMaxWidth().testTag("editChestField")
            )
            NumericTextField(
                text = uiState.armCm,
                onTextChange = viewModel::onArmChanged,
                label = "Brazo (cm, opcional)",
                maxIntDigits = 3,
                maxDecimals = 1,
                modifier = Modifier.fillMaxWidth().testTag("editArmField")
            )
            NumericTextField(
                text = uiState.legCm,
                onTextChange = viewModel::onLegChanged,
                label = "Pierna (cm, opcional)",
                maxIntDigits = 3,
                maxDecimals = 1,
                modifier = Modifier.fillMaxWidth().testTag("editLegField")
            )
            NumericTextField(
                text = uiState.calfCm,
                onTextChange = viewModel::onCalfChanged,
                label = "Pantorrilla (cm, opcional)",
                maxIntDigits = 3,
                maxDecimals = 1,
                modifier = Modifier.fillMaxWidth().testTag("editCalfField")
            )
            NumericTextField(
                text = uiState.gluteCm,
                onTextChange = viewModel::onGluteChanged,
                label = "Glúteo (cm, opcional)",
                maxIntDigits = 3,
                maxDecimals = 1,
                modifier = Modifier.fillMaxWidth().testTag("editGluteField")
            )
            NumericTextField(
                text = uiState.forearmCm,
                onTextChange = viewModel::onForearmChanged,
                label = "Antebrazo (cm, opcional)",
                maxIntDigits = 3,
                maxDecimals = 1,
                modifier = Modifier.fillMaxWidth().testTag("editForearmField")
            )
            NumericTextField(
                text = uiState.shoulderCm,
                onTextChange = viewModel::onShoulderChanged,
                label = "Hombro (cm, opcional)",
                maxIntDigits = 3,
                maxDecimals = 1,
                modifier = Modifier.fillMaxWidth().testTag("editShoulderField")
            )
            NumericTextField(
                text = uiState.wristCm,
                onTextChange = viewModel::onWristChanged,
                label = "Muñeca (cm, opcional)",
                maxIntDigits = 3,
                maxDecimals = 1,
                modifier = Modifier.fillMaxWidth().testTag("editWristField")
            )

            Button(
                onClick = {
                    scope.launch {
                        val saved = viewModel.save()
                        if (saved) withContext(Dispatchers.Main) { onClose() }
                    }
                },
                enabled = uiState.canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saveMeasurementEditButton")
            ) {
                Text("Guardar")
            }
        }
    }
}
