package com.example.fitswap.ui.screens.exercises

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.example.fitswap.ui.screens.activeworkout.ExerciseDemo
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.ui.common.AppTopBar

@Composable
fun ExerciseCatalogScreen(
    navigationIcon: @Composable () -> Unit,
    onExerciseClick: (exerciseId: String) -> Unit,
    onAddExercise: (() -> Unit)? = null,
    viewModel: ExerciseCatalogViewModel = hiltViewModel(),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val exercises by viewModel.exercises.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var galleryIndex by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            AppTopBar(title = "Ejercicios", navigationIcon = navigationIcon)
        },
        floatingActionButton = {
            if (onAddExercise != null) {
                FloatingActionButton(onClick = onAddExercise, modifier = Modifier.testTag("addExerciseButton")) {
                    Icon(Icons.Filled.Add, contentDescription = "Agregar ejercicio")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::updateQuery,
                label = { Text("Buscar / filtrar") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .testTag("exerciseSearchField")
            )

            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Historial") }, modifier = Modifier.testTag("tabHistory"))
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Galería") }, modifier = Modifier.testTag("tabGallery"))
            }

            if (tab == 1 && exercises.isNotEmpty()) {
                GalleryPager(exercises = exercises, index = galleryIndex, onIndexChange = { galleryIndex = it })
            } else if (exercises.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sin resultados",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.testTag("noExercisesLabel")
                    )
                }
            } else {
                LazyColumn {
                    items(exercises, key = { it.id }) { exercise ->
                        ExerciseRow(exercise = exercise, onClick = { onExerciseClick(exercise.id) })
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseRow(exercise: Exercise, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("exerciseItem_${exercise.id}")
            .padding(16.dp)
    ) {
        Text(exercise.name, style = MaterialTheme.typography.titleMedium)
        Text(
            text = "${exercise.muscleGroup} · ${exercise.equipment}",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun GalleryPager(exercises: List<Exercise>, index: Int, onIndexChange: (Int) -> Unit) {
    val i = index.coerceIn(0, exercises.lastIndex)
    val exercise = exercises[i]
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(exercise.name, style = MaterialTheme.typography.titleLarge)
            Text(
                text = "${exercise.muscleGroup} · ${exercise.equipment}",
                style = MaterialTheme.typography.bodyMedium
            )
            ExerciseDemo(exercise = exercise, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
        }
        HorizontalDivider()
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { onIndexChange((i - 1 + exercises.size) % exercises.size) },
                modifier = Modifier.testTag("galleryPrevious")
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                Text("Anterior")
            }
            Text("${i + 1} / ${exercises.size}", style = MaterialTheme.typography.bodyMedium)
            Button(
                onClick = { onIndexChange((i + 1) % exercises.size) },
                modifier = Modifier.testTag("galleryNext")
            ) {
                Text("Siguiente")
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        }
    }
}
