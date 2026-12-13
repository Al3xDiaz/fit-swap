package com.example.fitswap.ui.screens.activeworkout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.fitswap.domain.model.Exercise

/** Ruta (en assets) de la animación propia de un ejercicio del catálogo, o nula si no existe. */
@Composable
fun rememberExerciseAnimation(exercise: Exercise): String? {
    val context = LocalContext.current
    return remember(exercise.slug) {
        exercise.slug?.let { slug ->
            val path = "exercises/$slug.gif"
            if (runCatching { context.assets.open(path).close() }.isSuccess) path else null
        }
    }
}

/**
 * Demostración visual de un ejercicio, en orden de preferencia:
 * 1. Animación propia de FitSwap (GIF original incluido en la app, sin restricciones de licencia).
 * 2. Un aviso simple de que todavía no hay animación.
 */
@Composable
fun ExerciseDemo(exercise: Exercise, modifier: Modifier = Modifier) {
    val animation = rememberExerciseAnimation(exercise)
    Column(modifier = modifier.testTag("exerciseDemo"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (animation != null) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
                Column {
                    AsyncImage(
                        model = "file:///android_asset/$animation",
                        contentDescription = "Animación de ${exercise.name}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp, max = 320.dp).testTag("exerciseAnimation"),
                    )
                    Text(
                        "Animación original de FitSwap",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
            return@Column
        }
        Text(
            "Sin animación todavía.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.testTag("exerciseNoAnimation"),
        )
    }
}
