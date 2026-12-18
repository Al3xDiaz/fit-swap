package com.example.fitswap.ui.screens.settings

import com.example.fitswap.ui.components.AutoSaveStatus
import com.example.fitswap.ui.components.AutoSaveStatusIcon
import com.example.fitswap.ui.components.NumericTextField
import com.example.fitswap.ui.components.rememberAutoSaver
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import com.example.fitswap.timer.cardioChannelSettingsIntent
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.fitswap.domain.model.AppTheme
import com.example.fitswap.domain.model.DEFAULT_CARDIO_GRACE_SECONDS
import com.example.fitswap.domain.model.MAX_CARDIO_GRACE_SECONDS
import com.example.fitswap.domain.model.MIN_CARDIO_GRACE_SECONDS
import com.example.fitswap.domain.model.BiologicalSex
import com.example.fitswap.domain.model.ColorPalette
import com.example.fitswap.domain.model.UiDensity
import com.example.fitswap.domain.model.UnitSystem
import com.example.fitswap.ui.common.AppTopBar
import com.example.fitswap.ui.common.MenuNavigationIcon

@Composable
fun SettingsScreen(
    onMenuClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            AppTopBar(title = "Configuraciones", navigationIcon = { MenuNavigationIcon(onMenuClick = onMenuClick) })
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            SettingsSection(title = "Perfil") {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    SexOption(
                        label = "Masculino",
                        selected = profile.biologicalSex == BiologicalSex.MALE,
                        onClick = { viewModel.onSexSelected(BiologicalSex.MALE) },
                        testTag = "sexOption_MALE",
                    )
                    SexOption(
                        label = "Femenino",
                        selected = profile.biologicalSex == BiologicalSex.FEMALE,
                        onClick = { viewModel.onSexSelected(BiologicalSex.FEMALE) },
                        testTag = "sexOption_FEMALE",
                    )
                }
                // Límite: 3 cifras enteras y 1 decimal (p. ej. 175.5). Estado de texto local: ver NumericTextField.
                // Guardado automático: debounce, al perder el foco y al salir (ver AutoSaver).
                val heightSaver = rememberAutoSaver(
                    externalValue = profile.heightCm,
                    isValid = SettingsViewModel::isValidHeight,
                    requiresBlur = { it == null },
                    save = viewModel::saveHeight,
                )
                val heightStatus by heightSaver.status.collectAsState()
                NumericTextField(
                    value = profile.heightCm,
                    onValueChange = heightSaver::onChange,
                    label = "Altura (cm)",
                    maxIntDigits = 3,
                    maxDecimals = 1,
                    trailingIcon = { AutoSaveStatusIcon(heightStatus, tag = "heightSyncIcon") },
                    supportingText = if (heightStatus == AutoSaveStatus.Invalid) "Rango 50–250 cm" else null,
                    modifier = Modifier
                        .testTag("heightField")
                        .onFocusChanged { heightSaver.onFocusChanged(it.hasFocus) }
                )
            }
            SettingsSection(title = "Tema") {
                AppTheme.entries.forEach { theme ->
                    SettingsOptionRow(
                        label = themeLabel(theme),
                        selected = settings.theme == theme,
                        onClick = { viewModel.onThemeSelected(theme) },
                        testTag = "themeOption_${theme.name}"
                    )
                }
            }
            SettingsSection(title = "Paleta de colores") {
                ColorPalette.entries.forEach { palette ->
                    SettingsOptionRow(
                        label = colorPaletteLabel(palette),
                        selected = settings.colorPalette == palette,
                        onClick = { viewModel.onColorPaletteSelected(palette) },
                        testTag = "colorPaletteOption_${palette.name}"
                    )
                }
            }
            SettingsSection(title = "Densidad de UI") {
                UiDensity.entries.forEach { density ->
                    SettingsOptionRow(
                        label = uiDensityLabel(density),
                        selected = settings.uiDensity == density,
                        onClick = { viewModel.onUiDensitySelected(density) },
                        testTag = "densityOption_${density.name}"
                    )
                }
            }
            SettingsSection(title = "Sistema de unidades") {
                UnitSystem.entries.forEach { unitSystem ->
                    SettingsOptionRow(
                        label = unitSystemLabel(unitSystem),
                        selected = settings.unitSystem == unitSystem,
                        onClick = { viewModel.onUnitSystemSelected(unitSystem) },
                        testTag = "unitSystemOption_${unitSystem.name}"
                    )
                }
            }
            SettingsSection(title = "Timer de descanso entre series") {
                restTimerOptionsSeconds.forEach { seconds ->
                    SettingsOptionRow(
                        label = restTimerLabel(seconds),
                        selected = settings.restTimerSeconds == seconds,
                        onClick = { viewModel.onRestTimerSecondsSelected(seconds) },
                        testTag = "restTimerOption_$seconds"
                    )
                }
            }
            SettingsSection(title = "Cuenta atrás del cardio") {
                // Recuerda el último valor para reactivar el interruptor (si nunca hubo, 5).
                var lastGrace by remember { mutableIntStateOf(DEFAULT_CARDIO_GRACE_SECONDS) }
                LaunchedEffect(settings.cardioGraceSeconds) {
                    if (settings.cardioGraceSeconds > 0) lastGrace = settings.cardioGraceSeconds
                }
                val graceEnabled = settings.cardioGraceSeconds > 0
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Cuenta atrás antes de iniciar",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = graceEnabled,
                        onCheckedChange = { viewModel.onCardioGraceSecondsSelected(if (it) lastGrace else 0) },
                        modifier = Modifier.testTag("graceSwitch"),
                    )
                }
                if (graceEnabled) {
                    // Solo se guardan valores 1..15; vacío o fuera de rango se queda sin guardar.
                    NumericTextField(
                        value = settings.cardioGraceSeconds.toDouble(),
                        onValueChange = { v ->
                            val seconds = v?.toInt()
                            if (seconds != null && seconds in MIN_CARDIO_GRACE_SECONDS..MAX_CARDIO_GRACE_SECONDS) {
                                viewModel.onCardioGraceSecondsSelected(seconds)
                            }
                        },
                        label = "Segundos",
                        maxIntDigits = 2,
                        maxDecimals = 0,
                        supportingText = "De $MIN_CARDIO_GRACE_SECONDS a $MAX_CARDIO_GRACE_SECONDS s",
                        modifier = Modifier.testTag("graceSecondsField"),
                    )
                }
            }
            SettingsSection(title = "Avisos") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sonido y vibración de avisos", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Fin de descanso y cambios de fase del cardio. Respeta el modo silencio.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.alertsEnabled,
                        onCheckedChange = viewModel::onAlertsEnabledChanged,
                        modifier = Modifier.testTag("alertsSwitch"),
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val context = LocalContext.current
                    Text(
                        "Si la tarjeta del cardio no aparece con el teléfono bloqueado, revisa los ajustes de " +
                            "notificaciones del sistema (mostrar en pantalla de bloqueo y notificaciones silenciosas).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = { context.startActivity(cardioChannelSettingsIntent(context)) },
                        modifier = Modifier.fillMaxWidth().testTag("cardioNotificationSettingsButton"),
                    ) { Text("Ajustes de notificaciones del cardio") }
                }
            }
        }
    }
}

private val restTimerOptionsSeconds = listOf(30, 60, 90, 120, 180)

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun SettingsOptionRow(label: String, selected: Boolean, onClick: () -> Unit, testTag: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(vertical = 4.dp)
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun SexOption(label: String, selected: Boolean, onClick: () -> Unit, testTag: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(text = label, modifier = Modifier.padding(start = 4.dp))
    }
}

private fun colorPaletteLabel(palette: ColorPalette): String = when (palette) {
    ColorPalette.DYNAMIC -> "Dinámica (Material You)"
    ColorPalette.CLASSIC -> "Clásica"
    ColorPalette.ENERGY -> "Energía"
    ColorPalette.STEEL -> "Acero"
    ColorPalette.NEON -> "Neón"
}

private fun themeLabel(theme: AppTheme): String = when (theme) {
    AppTheme.LIGHT -> "Claro"
    AppTheme.DARK -> "Oscuro"
    AppTheme.SYSTEM -> "Seguir sistema"
}

private fun uiDensityLabel(uiDensity: UiDensity): String = when (uiDensity) {
    UiDensity.COMPACT -> "Compacta"
    UiDensity.COMFORTABLE -> "Cómoda"
}

private fun unitSystemLabel(unitSystem: UnitSystem): String = when (unitSystem) {
    UnitSystem.METRIC -> "Métrico (kg, cm)"
    UnitSystem.IMPERIAL -> "Imperial (lb, in)"
}

private fun restTimerLabel(seconds: Int): String =
    if (seconds >= 60) "${seconds / 60} min" + if (seconds % 60 != 0) " ${seconds % 60} s" else ""
    else "$seconds s"
