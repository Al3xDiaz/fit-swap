package com.example.fitswap.ui.screens.exercises

import androidx.lifecycle.SavedStateHandle
import com.example.fitswap.MainDispatcherRule
import com.example.fitswap.data.repository.fake.ExerciseCatalog
import com.example.fitswap.data.repository.fake.FakeExerciseRepository
import com.example.fitswap.data.repository.fake.FakeGalleryRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ExerciseDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val gallery = FakeGalleryRepository()

    private fun viewModel(id: String) = ExerciseDetailViewModel(
        SavedStateHandle(mapOf("exerciseId" to id)),
        FakeExerciseRepository(),
        gallery,
    )

    @Test
    fun `expone el ejercicio pedido y el orden completo del catalogo`() = runTest {
        val target = ExerciseCatalog.allExercises[2]
        val vm = viewModel(target.id)

        assertEquals(target, vm.exercise.first { it != null })
        assertEquals(ExerciseCatalog.allExercises.map { it.id }, vm.allExerciseIds.first { it.isNotEmpty() })
    }

    @Test
    fun `agregar media la muestra en la galeria del ejercicio`() = runTest {
        val vm = viewModel(ExerciseCatalog.allExercises.first().id)

        vm.addGalleryMedia("content://foto/1", isVideo = false)

        val items = vm.galleryItems.first { it.isNotEmpty() }
        assertEquals("content://foto/1", items.single().uri)
    }
}
