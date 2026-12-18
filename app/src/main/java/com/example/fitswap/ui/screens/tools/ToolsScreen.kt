package com.example.fitswap.ui.screens.tools

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.fitswap.BuildConfig
import com.example.fitswap.data.debug.DebugFlags
import com.example.fitswap.ui.common.AppTopBar
import com.example.fitswap.ui.common.ConfirmDialog
import com.example.fitswap.ui.common.MenuNavigationIcon
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlinx.coroutines.launch

private const val EXPORT_FILE_NAME = "fitswap-backup.json"

@Composable
fun ToolsScreen(
    onMenuClick: () -> Unit,
    viewModel: ToolsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val json = viewModel.buildExportJson()
                // "wt" trunca el archivo: con el modo por defecto ("w") Android moderno puede dejar bytes
                // sobrantes al sobrescribir un respaldo más grande y el JSON quedaría corrupto.
                val stream = context.contentResolver.openOutputStream(uri, "wt")
                    ?: error("no se pudo abrir el archivo para escribir")
                stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                viewModel.onExportSucceeded()
            } catch (e: Exception) {
                viewModel.onExportFailed(e.message ?: "no se pudo escribir el archivo")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BufferedReader(InputStreamReader(stream)).readText()
                }
            } catch (e: Exception) {
                null
            }
            if (text != null) {
                viewModel.importFromJson(text)
            } else {
                viewModel.onImportFailed("no se pudo leer el archivo")
            }
        }
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(title = "Herramientas", navigationIcon = { MenuNavigationIcon(onMenuClick = onMenuClick) })
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Backup de tus datos", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Incluye rutinas, historial, progresión, cardio, mediciones, perfil corporal, notas, " +
                    "ajustes, galería y tus ejercicios propios. Importar reemplaza esos datos y es todo o nada. " +
                    "Las fotos y videos no viajan en el archivo: en otro dispositivo pueden no abrirse.",
                style = MaterialTheme.typography.bodySmall,
            )
            Button(
                onClick = { exportLauncher.launch(EXPORT_FILE_NAME) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exportButton")
            ) { Text("Exportar") }
            Button(
                onClick = { importLauncher.launch(arrayOf("application/json")) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("importButton")
            ) { Text("Importar") }

            if (BuildConfig.DEBUG) {
                HorizontalDivider()
                Text(text = "Depuración", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Solo en builds debug. Borra historial, cardio, progresión, mediciones, notas y galería; " +
                        "conserva el catálogo y la rutina PPL x2.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(
                    onClick = viewModel::onClearDataRequested,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clearDataButton")
                ) { Text("Limpiar datos") }
                Text(
                    text = "Reaplica la rutina PPL x2 del catálogo en esta instalación (p. ej. para recibir cambios " +
                        "de rutina). No borra historial, notas, mediciones ni progresión.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(
                    onClick = viewModel::onResetRoutineRequested,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resetRoutineButton")
                ) { Text("Restablecer rutina PPL×2") }
                val debugContext = LocalContext.current
                var colorized by remember { mutableStateOf(DebugFlags.isCardioNotificationColorized(debugContext)) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Notificación del cardio coloreada (prueba)", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Fondo completo del color de la etapa, sin chip ni Live Update. " +
                                "Aplica al iniciar el siguiente cardio.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Switch(
                        checked = colorized,
                        onCheckedChange = {
                            colorized = it
                            DebugFlags.setCardioNotificationColorized(debugContext, it)
                        },
                        modifier = Modifier.testTag("debugColorizedNotificationSwitch"),
                    )
                }
            }
        }
    }

    if (BuildConfig.DEBUG && uiState.showClearDataConfirm) {
        ConfirmDialog(
            title = "¿Limpiar datos?",
            message = "Se borrará todo el historial y los datos de usuario (series, cardio, progresión, " +
                "mediciones, notas y galería). El catálogo y la rutina PPL x2 se conservan. No se puede deshacer.",
            onConfirm = viewModel::onClearDataConfirmed,
            onCancel = viewModel::onClearDataDismissed,
            confirmLabel = "Limpiar",
        )
    }

    if (BuildConfig.DEBUG && uiState.showResetRoutineConfirm) {
        ConfirmDialog(
            title = "¿Restablecer rutina PPL×2?",
            message = "Se reaplica la rutina del catálogo: se actualizan sus ejercicios y se retiran los que ya " +
                "no estén en el catálogo (o que agregaste a esa rutina), junto con las series del día de esos " +
                "ejercicios. El historial por ejercicio, cardio, notas, mediciones y progresión se conservan.",
            onConfirm = viewModel::onResetRoutineConfirmed,
            onCancel = viewModel::onResetRoutineDismissed,
            confirmLabel = "Restablecer",
        )
    }
}
