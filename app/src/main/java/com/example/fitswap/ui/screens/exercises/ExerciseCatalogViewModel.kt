package com.example.fitswap.ui.screens.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fitswap.data.repository.ExerciseRepository
import com.example.fitswap.domain.logic.ExerciseCatalogSearch
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.ExerciseType
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class ExerciseCatalogViewModel @Inject constructor(
    exerciseRepository: ExerciseRepository,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    /** Categoría seleccionada (fuerza, cardio, movilidad) o nula para todas. */
    private val _selectedType = MutableStateFlow<ExerciseType?>(null)
    val selectedType: StateFlow<ExerciseType?> = _selectedType.asStateFlow()

    val exercises: StateFlow<List<Exercise>> =
        combine(exerciseRepository.observeExercises(), _query, _selectedType) { allExercises, query, type ->
            ExerciseCatalogSearch.filter(allExercises.filter { type == null || it.type == type }, query)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectType(type: ExerciseType?) {
        _selectedType.value = type
    }

    fun updateQuery(newQuery: String) {
        _query.value = newQuery
    }
}
