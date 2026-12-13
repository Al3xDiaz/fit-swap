package com.example.fitswap.ui.screens.exercises

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fitswap.data.repository.ExerciseRepository
import com.example.fitswap.data.repository.GalleryRepository
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.GalleryItem
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Detalle de un ejercicio del catálogo: ficha (Técnica), galería propia y orden de recorrido. */
@HiltViewModel
class ExerciseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val exerciseRepository: ExerciseRepository,
    private val galleryRepository: GalleryRepository,
) : ViewModel() {

    val exerciseId: String = checkNotNull(savedStateHandle["exerciseId"])

    /** Ids del catálogo completo, en el orden de la lista (respaldo cuando no hay filtro activo). */
    val allExerciseIds: StateFlow<List<String>> =
        exerciseRepository.observeExercises()
            .map { list -> list.map(Exercise::id) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val exercise: StateFlow<Exercise?> =
        exerciseRepository.observeExercises()
            .map { list -> list.firstOrNull { it.id == exerciseId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val galleryItems: StateFlow<List<GalleryItem>> =
        galleryRepository.observeGallery(exerciseId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addGalleryMedia(uri: String, isVideo: Boolean) {
        viewModelScope.launch { galleryRepository.addMedia(exerciseId, uri, isVideo) }
    }
}
