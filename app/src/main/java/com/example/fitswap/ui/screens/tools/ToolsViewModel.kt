package com.example.fitswap.ui.screens.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fitswap.data.repository.BackupRepository
import com.example.fitswap.data.repository.RoutineResetRepository
import com.example.fitswap.data.repository.UserDataResetRepository
import com.example.fitswap.data.repository.WorkoutSessionRepository
import com.example.fitswap.domain.logic.BackupCodec
import com.example.fitswap.domain.logic.BackupException
import kotlinx.coroutines.CancellationException
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ToolsUiState(val message: String? = null, val showClearDataConfirm: Boolean = false,
    val showResetRoutineConfirm: Boolean = false,
)

/**
 * El I/O de archivos (SAF) vive en `ToolsScreen`, no acá — este ViewModel es JVM puro para poder
 * testear el round-trip export→import sin depender de `Context`/`ContentResolver`.
 */
@HiltViewModel
class ToolsViewModel @Inject constructor(
    private val backupRepository: BackupRepository,
    private val userDataResetRepository: UserDataResetRepository,
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val routineResetRepository: RoutineResetRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ToolsUiState())
    val uiState: StateFlow<ToolsUiState> = _uiState.asStateFlow()

    suspend fun buildExportJson(): String = BackupCodec.encode(backupRepository.exportData())

    fun onExportSucceeded() {
        _uiState.update { it.copy(message = "Exportación completa") }
    }

    fun onExportFailed(reason: String) {
        _uiState.update { it.copy(message = "Error al exportar: $reason") }
    }

    fun onImportFailed(reason: String) {
        _uiState.update { it.copy(message = "Error al importar: $reason") }
    }

    /**
     * Importa un respaldo de forma atómica: primero decodifica y valida el texto completo (JSON
     * inválido, versión futura o datos absurdos se rechazan sin tocar nada) y luego aplica todo en
     * una sola transacción ([BackupRepository.importData]). Ante cualquier fallo los datos
     * quedan como estaban.
     */
    suspend fun importFromJson(jsonText: String) {
        try {
            val data = BackupCodec.decode(jsonText)
            backupRepository.importData(data)
            _uiState.update { it.copy(message = "Importación completa") }
        } catch (e: CancellationException) {
            throw e
        } catch (e: BackupException) {
            _uiState.update { it.copy(message = "Error al importar: ${e.message}") }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(message = "Error al importar: ${e.message ?: "falló la importación"}. No se modificó ningún dato.")
            }
        }
    }

    // --- Depuración (la UI solo lo muestra en builds debug) ---

    fun onClearDataRequested() {
        _uiState.update { it.copy(showClearDataConfirm = true) }
    }

    fun onClearDataDismissed() {
        _uiState.update { it.copy(showClearDataConfirm = false) }
    }

    /** Borra el historial y los datos de usuario conservando catálogo y rutinas (ver
     * [UserDataResetRepository]); también limpia las sustituciones de la sesión en memoria. */
    fun onClearDataConfirmed() {
        _uiState.update { it.copy(showClearDataConfirm = false) }
        viewModelScope.launch {
            try {
                userDataResetRepository.clearUserData()
                workoutSessionRepository.clearAll()
                _uiState.update { it.copy(message = "Datos de usuario borrados") }
            } catch (e: Exception) {
                _uiState.update { it.copy(message = "Error al limpiar datos: ${e.message ?: "desconocido"}") }
            }
        }
    }

    fun onResetRoutineRequested() {
        _uiState.update { it.copy(showResetRoutineConfirm = true) }
    }

    fun onResetRoutineDismissed() {
        _uiState.update { it.copy(showResetRoutineConfirm = false) }
    }

    /** Reaplica la rutina PPL x2 del catálogo sin borrar historial, notas, mediciones ni
     * progresión (ver [RoutineResetRepository]); limpia las sustituciones de sesión en memoria
     * porque apuntan a slots de rutina que pueden haber cambiado. */
    fun onResetRoutineConfirmed() {
        _uiState.update { it.copy(showResetRoutineConfirm = false) }
        viewModelScope.launch {
            try {
                val result = routineResetRepository.resetCatalogRoutine()
                workoutSessionRepository.clearAll()
                _uiState.update {
                    it.copy(message = "Rutina PPL x2 restablecida (${result.removedSlots} ejercicios y ${result.removedDays} días retirados)")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(message = "Error al restablecer la rutina: ${e.message ?: "desconocido"}") }
            }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }
}
