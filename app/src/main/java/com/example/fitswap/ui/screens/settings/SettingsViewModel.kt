package com.example.fitswap.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fitswap.data.repository.BodyProfileRepository
import com.example.fitswap.data.repository.SettingsRepository
import com.example.fitswap.domain.model.AppSettings
import com.example.fitswap.domain.model.AppTheme
import com.example.fitswap.domain.model.BiologicalSex
import com.example.fitswap.domain.model.BodyProfile
import com.example.fitswap.domain.model.ColorPalette
import com.example.fitswap.domain.model.MAX_CARDIO_GRACE_SECONDS
import com.example.fitswap.domain.model.MIN_CARDIO_GRACE_SECONDS
import com.example.fitswap.domain.model.UiDensity
import com.example.fitswap.domain.model.UnitSystem
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val bodyProfileRepository: BodyProfileRepository,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val profile: StateFlow<BodyProfile> = bodyProfileRepository.observeProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BodyProfile())

    fun onThemeSelected(theme: AppTheme) {
        viewModelScope.launch { settingsRepository.updateTheme(theme) }
    }

    fun onUiDensitySelected(uiDensity: UiDensity) {
        viewModelScope.launch { settingsRepository.updateUiDensity(uiDensity) }
    }

    fun onUnitSystemSelected(unitSystem: UnitSystem) {
        viewModelScope.launch { settingsRepository.updateUnitSystem(unitSystem) }
    }

    fun onRestTimerSecondsSelected(restTimerSeconds: Int) {
        viewModelScope.launch { settingsRepository.updateRestTimerSeconds(restTimerSeconds) }
    }

    fun onColorPaletteSelected(colorPalette: ColorPalette) {
        viewModelScope.launch { settingsRepository.updateColorPalette(colorPalette) }
    }

    fun onAlertsEnabledChanged(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAlertsEnabled(enabled) }
    }

    /** Guarda la gracia (0 = desactivada, 1..15 s); fuera de rango no se guarda y devuelve `false`. */
    fun onCardioGraceSecondsSelected(seconds: Int): Boolean {
        if (!isValidCardioGrace(seconds)) return false
        viewModelScope.launch { settingsRepository.updateCardioGraceSeconds(seconds) }
        return true
    }

    /** Las escrituras del perfil leen-modifican-escriben; el mutex las serializa en orden de llegada
     * para que dos cambios seguidos (p. ej. teclear "1", "16", "160") no se pisen entre sí. */
    private val profileMutex = Mutex()

    fun onSexSelected(sex: BiologicalSex) {
        viewModelScope.launch {
            profileMutex.withLock {
                val current = bodyProfileRepository.observeProfile().first()
                bodyProfileRepository.updateProfile(current.copy(biologicalSex = sex))
            }
        }
    }

    /**
     * Guarda la altura (`null` = borrarla; el resto del perfil no cambia) y devuelve si Room
     * confirmó la escritura. El trabajo corre en [viewModelScope], así que termina aunque quien
     * llama se cancele (p. ej. al salir de la pantalla). Valores fuera de rango no se guardan.
     */
    suspend fun saveHeight(heightCm: Double?): Boolean {
        if (!isValidHeight(heightCm)) return false
        return viewModelScope.async {
            try {
                profileMutex.withLock {
                    val current = bodyProfileRepository.observeProfile().first()
                    if (current.heightCm != heightCm) {
                        bodyProfileRepository.updateProfile(current.copy(heightCm = heightCm))
                    }
                }
                true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
        }.await()
    }

    companion object {
        fun isValidCardioGrace(seconds: Int): Boolean = seconds == 0 || seconds in MIN_CARDIO_GRACE_SECONDS..MAX_CARDIO_GRACE_SECONDS

        val HEIGHT_RANGE_CM = 50.0..250.0

        /** `null` (borrar) es válido; si hay valor debe estar en [HEIGHT_RANGE_CM]. */
        fun isValidHeight(heightCm: Double?): Boolean = heightCm == null || heightCm in HEIGHT_RANGE_CM
    }
}
