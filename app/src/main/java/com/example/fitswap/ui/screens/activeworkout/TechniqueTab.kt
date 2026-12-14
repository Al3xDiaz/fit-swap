package com.example.fitswap.ui.screens.activeworkout

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.fitswap.domain.model.Exercise
import com.example.fitswap.domain.model.GalleryItem

/**
 * Pestaña "Técnica", compartida por el ejercicio en curso y el detalle del catálogo: primero la
 * demostración (animación propia o imágenes abiertas con su atribución), luego las indicaciones
 * (`notes`), el botón de búsqueda web y las fotos/videos propios, con un botón (+) para agregar más.
 */
@Composable
fun TechniqueTab(
    exercise: Exercise?,
    galleryItems: List<GalleryItem>,
    onAddMedia: (uri: String, isVideo: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        // Acceso persistente para que la foto siga viéndose tras reiniciar la app.
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val isVideo = context.contentResolver.getType(uri)?.startsWith("video/") == true
        onAddMedia(uri.toString(), isVideo)
    }
    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(96.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            modifier = Modifier.fillMaxSize().testTag("galleryGrid"),
        ) {
            if (exercise != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExerciseDemo(exercise, modifier = Modifier.fillMaxWidth())
                        val notes = exercise.notes
                        Text(
                            text = if (notes.isNullOrBlank()) "Sin indicaciones para este ejercicio todavía." else notes,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.testTag("techniqueNotes"),
                        )
                        TextButton(onClick = {
                            openHttps(
                                uriHandler,
                                "https://www.google.com/search?q=" +
                                    android.net.Uri.encode("${exercise.name} técnica correcta ejercicio"),
                            )
                        }) { Text("Buscar técnica en la web") }
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    if (galleryItems.isEmpty()) "Tus fotos y videos: sin fotos ni videos todavía"
                    else "Tus fotos y videos",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            items(galleryItems, key = { it.id }) { item -> GalleryTile(item) }
        }
        FloatingActionButton(
            onClick = {
                pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("addGalleryMediaButton"),
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Agregar foto o video")
        }
    }
}

@Composable
private fun GalleryTile(item: GalleryItem) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .testTag("galleryItem_${item.id}")
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (item.isVideo) {
            Text("▶ Video", style = MaterialTheme.typography.labelMedium)
        } else {
            AsyncImage(
                model = item.uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
