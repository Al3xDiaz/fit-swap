package com.example.fitswap.ui.screens.settings

import com.example.fitswap.MainDispatcherRule
import com.example.fitswap.data.repository.BodyProfileRepository
import com.example.fitswap.domain.model.BodyProfile
import kotlinx.coroutines.flow.flowOf
import com.example.fitswap.data.repository.fake.FakeBodyProfileRepository
import com.example.fitswap.data.repository.fake.FakeSettingsRepository
import com.example.fitswap.domain.model.BiologicalSex
import com.example.fitswap.domain.model.ColorPalette
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun viewModel(
        settingsRepository: FakeSettingsRepository = FakeSettingsRepository(),
        profileRepository: FakeBodyProfileRepository = FakeBodyProfileRepository(),
    ) = SettingsViewModel(settingsRepository, profileRepository)

    @Test
    fun `elegir sexo actualiza el perfil sin tocar la altura ya guardada`() = runTest {
        val profileRepository = FakeBodyProfileRepository()
        val viewModel = viewModel(profileRepository = profileRepository)
        viewModel.saveHeight(180.0)

        viewModel.onSexSelected(BiologicalSex.MALE)

        val profile = viewModel.profile.first { it.biologicalSex != null }
        assertEquals(BiologicalSex.MALE, profile.biologicalSex)
        assertEquals(180.0, profile.heightCm)
    }

    @Test
    fun `altura nula borra la altura sin tocar el sexo`() = runTest {
        val viewModel = viewModel()
        viewModel.onSexSelected(BiologicalSex.FEMALE)
        viewModel.saveHeight(170.0)
        viewModel.saveHeight(null)

        val profile = viewModel.profile.first { it.heightCm == null && it.biologicalSex != null }
        assertEquals(BiologicalSex.FEMALE, profile.biologicalSex)
        assertEquals(null, profile.heightCm)
    }

    @Test
    fun `escribir altura paso a paso deja el ultimo valor`() = runTest {
        val viewModel = viewModel()
        viewModel.saveHeight(150.0)
        viewModel.saveHeight(160.0)
        viewModel.saveHeight(165.0)

        assertEquals(165.0, viewModel.profile.first { it.heightCm == 165.0 }.heightCm)
    }

    @Test
    fun `elegir paleta de colores se refleja en settings`() = runTest {
        val settingsRepository = FakeSettingsRepository()
        val viewModel = viewModel(settingsRepository = settingsRepository)

        viewModel.onColorPaletteSelected(ColorPalette.NEON)

        assertEquals(ColorPalette.NEON, viewModel.settings.first { it.colorPalette == ColorPalette.NEON }.colorPalette)
    }

    @Test
    fun `el interruptor de avisos esta activado por defecto y se puede apagar y encender`() = runTest {
        val settingsRepository = FakeSettingsRepository()
        val viewModel = viewModel(settingsRepository = settingsRepository)
        assertEquals(true, settingsRepository.observeSettings().first().alertsEnabled)

        viewModel.onAlertsEnabledChanged(false)
        assertEquals(false, settingsRepository.observeSettings().first().alertsEnabled)

        viewModel.onAlertsEnabledChanged(true)
        assertEquals(true, settingsRepository.observeSettings().first().alertsEnabled)
    }

    @Test
    fun `saveHeight devuelve true al guardar y false fuera de rango sin tocar la altura`() = runTest {
        val viewModel = viewModel()

        assertEquals(true, viewModel.saveHeight(172.5))
        assertEquals(false, viewModel.saveHeight(16.0))
        assertEquals(false, viewModel.saveHeight(300.0))

        assertEquals(172.5, viewModel.profile.first { it.heightCm != null }.heightCm)
    }

    @Test
    fun `saveHeight devuelve false si Room falla`() = runTest {
        val failing = object : BodyProfileRepository {
            override fun observeProfile() = flowOf(BodyProfile())
            override suspend fun updateProfile(profile: BodyProfile) = throw IllegalStateException("disco lleno")
        }
        val viewModel = SettingsViewModel(FakeSettingsRepository(), failing)

        assertEquals(false, viewModel.saveHeight(170.0))
    }

    @Test
    fun `la gracia del cardio es 5 por defecto y acepta 0 y 1 a 15`() = runTest {
        val settingsRepository = FakeSettingsRepository()
        val viewModel = viewModel(settingsRepository = settingsRepository)
        assertEquals(5, settingsRepository.observeSettings().first().cardioGraceSeconds)

        listOf(0, 1, 10, 15, 5).forEach { seconds ->
            assertEquals(true, viewModel.onCardioGraceSecondsSelected(seconds))
            assertEquals(seconds, settingsRepository.observeSettings().first().cardioGraceSeconds)
        }
    }

    @Test
    fun `una gracia fuera de rango no se guarda`() = runTest {
        val settingsRepository = FakeSettingsRepository()
        val viewModel = viewModel(settingsRepository = settingsRepository)

        listOf(-1, 16, 99).forEach { assertEquals(false, viewModel.onCardioGraceSecondsSelected(it)) }

        assertEquals(5, settingsRepository.observeSettings().first().cardioGraceSeconds)
    }
}
