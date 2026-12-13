package com.example.fitswap.ui.screens.activeworkout

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import androidx.compose.material3.CircularProgressIndicator
import com.example.fitswap.domain.model.Exercise

/** Una acción rápida: botón circular con ícono y una etiqueta corta debajo. */
private data class QuickAction(
    val tag: String,
    val icon: ImageVector,
    val label: String,
    val description: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
)

/**
 * Fila de botones circulares de acceso rápido, debajo del título y solo en el ejercicio en
 * progreso: cambiar por una alternativa, ver técnica, notas, descanso (+30 s; saltar si ya corre)
 * e historial.
 */
@Composable
fun ExerciseQuickActions(
    restRunning: Boolean,
    onSwap: () -> Unit,
    onTechnique: () -> Unit,
    onNotes: () -> Unit,
    onAddRest: () -> Unit,
    onSkipRest: () -> Unit,
    onHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actions = listOf(
        QuickAction("swapExerciseButton", Icons.Filled.SwapHoriz, "Alternativa", "Cambiar por un ejercicio alternativo", onSwap),
        QuickAction("quickAction_technique", Icons.Filled.Info, "Técnica", "Ver técnica e imágenes del ejercicio", onTechnique),
        QuickAction("quickAction_notes", Icons.Filled.EditNote, "Notas", "Abrir las notas del ejercicio", onNotes),
        if (restRunning) {
            QuickAction("quickAction_rest", Icons.Filled.Timer, "+30 s", "Sumar 30 segundos al descanso", onAddRest)
        } else {
            QuickAction("quickAction_rest", Icons.Filled.Timer, "Descanso", "Iniciar un descanso de 30 segundos", onAddRest)
        },
        QuickAction("quickAction_history", Icons.Filled.History, "Historial", "Ver el historial del ejercicio", onHistory),
    ).let { base ->
        // "Saltar" va primero mientras corre el descanso: en pantallas de ~360 dp el final de la
        // fila queda fuera de vista y es justo cuando más se necesita.
        if (restRunning) {
            listOf(QuickAction("quickAction_skipRest", Icons.Filled.SkipNext, "Saltar", "Saltar el descanso en curso", onSkipRest)) + base
        } else base
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        actions.forEach { action ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(64.dp),
            ) {
                FilledTonalIconButton(
                    onClick = action.onClick,
                    enabled = action.enabled,
                    shape = CircleShape,
                    modifier = Modifier.size(52.dp).testTag(action.tag),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(),
                ) {
                    Icon(action.icon, contentDescription = action.description)
                }
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    // La etiqueta es visual: el botón ya tiene su descripción para TalkBack.
                    modifier = Modifier.padding(top = 4.dp).clearAndSetSemantics { },
                )
            }
        }
    }
}

/** Abre solo enlaces https (los enlaces vienen de un asset, pero no se confía en el esquema). */
private fun openHttps(uriHandler: androidx.compose.ui.platform.UriHandler, url: String) {
    if (!url.startsWith("https://")) return
    // Sin navegador instalado openUri lanza ActivityNotFoundException.
    runCatching { uriHandler.openUri(url) }
}

/**
 * Técnica del ejercicio: indicaciones del catálogo, imágenes de licencia abierta (enlazadas desde
 * wger.de, nunca copiadas) con su atribución obligatoria, y un enlace de búsqueda web cuando no
 * hay imagen propia. Las imágenes "aproximadas" se rotulan como variante.
 */
@Composable
fun TechniqueDialog(exercise: Exercise, onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(exercise.name) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).testTag("techniqueDialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                exercise.notes?.let { Text("Indicaciones: $it", style = MaterialTheme.typography.bodyMedium) }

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
        },
        confirmButton = {
            TextButton(onClick = {
                openHttps(
                    uriHandler,
                    "https://www.google.com/search?q=" + Uri.encode("${exercise.name} técnica correcta ejercicio"),
                )
            }) { Text("Buscar técnica en la web") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}
