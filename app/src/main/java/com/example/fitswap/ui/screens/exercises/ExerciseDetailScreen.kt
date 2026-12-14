package com.example.fitswap.ui.screens.exercises

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.fitswap.domain.logic.ExerciseCarousel
import com.example.fitswap.ui.common.AppTopBar
import com.example.fitswap.ui.common.BackNavigationIcon
import com.example.fitswap.ui.screens.activeworkout.TechniqueTab
import java.time.LocalDate

/**
 * Detalle de un ejercicio del catálogo: pestaña "Técnica" (animación, indicaciones y fotos propias)
 * y pestaña "Historial". [orderedIds] es el orden (ya filtrado) de la lista de origen para recorrer
 * con Anterior/Siguiente; si es null o no contiene el ejercicio se usa el catálogo completo.
 */
@Composable
fun ExerciseDetailScreen(
    orderedIds: List<String>?,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onEditCardioSession: (sessionId: String) -> Unit,
    onEditHistorySession: (date: LocalDate) -> Unit,
    onNavigateToExercise: (exerciseId: String) -> Unit,
    viewModel: ExerciseDetailViewModel = hiltViewModel(),
    historyViewModel: ExerciseHistoryViewModel = hiltViewModel(),
) {
    val exercise by viewModel.exercise.collectAsStateWithLifecycle()
    val galleryItems by viewModel.galleryItems.collectAsStateWithLifecycle()
    val allIds by viewModel.allExerciseIds.collectAsStateWithLifecycle()
    val historyState by historyViewModel.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val ids = orderedIds?.takeIf { viewModel.exerciseId in it } ?: allIds
    val position = ExerciseCarousel.position(ids, viewModel.exerciseId)
    val previousId = ExerciseCarousel.previous(ids, viewModel.exerciseId)
    val nextId = ExerciseCarousel.next(ids, viewModel.exerciseId)

    Scaffold(
        topBar = {
            AppTopBar(
                title = exercise?.name.orEmpty(),
                navigationIcon = { BackNavigationIcon(onBack = onBack) },
                actions = {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("editExerciseButton")) {
                        Icon(Icons.Filled.Edit, contentDescription = "Editar ejercicio")
                    }
                }
            )
        },
        bottomBar = {
            // Scaffold NO aplica los insets del sistema a un `bottomBar` propio (solo lo hacen
            // BottomAppBar/NavigationBar internamente): hay que consumir los de la barra de
            // navegación aquí. El fondo va antes del padding para que cubra también la zona de
            // la barra del sistema.
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(BottomAppBarDefaults.windowInsets)
            ) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { previousId?.let(onNavigateToExercise) },
                        enabled = previousId != null,
                        modifier = Modifier.testTag("exercisePrevious")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                        Text("Anterior")
                    }
                    Text(
                        text = position?.let { "${it.first}/${it.second}" }.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.testTag("exercisePosition")
                    )
                    Button(
                        onClick = { nextId?.let(onNavigateToExercise) },
                        enabled = nextId != null,
                        modifier = Modifier.testTag("exerciseNext")
                    ) {
                        Text("Siguiente")
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            SecondaryTabRow(selectedTabIndex = tab) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = { Text("Técnica") },
                    modifier = Modifier.testTag("tabTechnique")
                )
                Tab(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    text = { Text("Historial") },
                    modifier = Modifier.testTag("tabHistory")
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (tab == 0) {
                    TechniqueTab(
                        exercise = exercise,
                        galleryItems = galleryItems,
                        onAddMedia = viewModel::addGalleryMedia,
                    )
                } else {
                    ExerciseHistoryContent(
                        uiState = historyState,
                        onEditCardioSession = onEditCardioSession,
                        onEditHistorySession = onEditHistorySession,
                        onDeleteCardioSession = historyViewModel::deleteCardioSession,
                        onDeleteHistorySession = historyViewModel::deleteHistorySession,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}
