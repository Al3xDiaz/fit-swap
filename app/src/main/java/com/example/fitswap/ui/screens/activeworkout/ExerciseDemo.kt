package com.example.fitswap.ui.screens.activeworkout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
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
 * 2. Imágenes de licencia abierta enlazadas desde wger.de (con su atribución obligatoria).
 * 3. Un aviso de que todavía no hay imagen.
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
        val uriHandler = LocalUriHandler.current
    val media = exercise.media
    if (media != null && media.images.isNotEmpty()) {
        if (media.isApproximate) {
            Text(
                "Imagen de una variante cercana (otro equipo o posición), no del ejercicio exacto.",
                style = MaterialTheme.typography.labelMedium,
            )
        }
        media.images.forEach { image ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column {
                    Box(Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 260.dp)) {
                        SubcomposeAsyncImage(
                            model = image.url,
                            contentDescription = "Demostración de ${exercise.name}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 260.dp),
                            loading = { Box(Modifier.fillMaxWidth().heightIn(min = 160.dp), Alignment.Center) { CircularProgressIndicator() } },
                            error = {
                                Box(Modifier.fillMaxWidth().heightIn(min = 160.dp), Alignment.Center) {
                                    Text(
                                        "No se pudo cargar la imagen (¿sin conexión?)",
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Imagen: ${image.author} (wger.de)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable(role = Role.Button) { openHttps(uriHandler, image.sourceUrl) }
                                .heightIn(min = 48.dp)
                                .padding(vertical = 8.dp),
                        )
                        Text(
                            text = image.license,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable(role = Role.Button) { openHttps(uriHandler, image.licenseUrl) }
                                .heightIn(min = 48.dp)
                                .padding(vertical = 8.dp),
                        )
                    }
                }
            }
        }
    } else {
        Text(
            "Este ejercicio todavía no tiene imagen con licencia abierta.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
    }
}
