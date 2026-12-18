package com.example.fitswap.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.fitswap.timer.RestBubbleState
import com.example.fitswap.timer.RestKind
import com.example.fitswap.timer.RestSessions
import com.example.fitswap.timer.RestSessionHolder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlin.math.roundToInt

@HiltViewModel
class RestBubbleViewModel @Inject constructor(
    private val holder: RestSessionHolder,
) : ViewModel() {
    val bubble: StateFlow<RestBubbleState?> =
        holder.bubble.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun close() = holder.close()
    fun addThirtySeconds() = holder.extend(ADD_SECONDS)
    fun onFinishedTimeout() = holder.hideFinishedBubble()

    companion object {
        const val ADD_SECONDS = 30
    }
}

/**
 * Overlay a nivel de app (se monta sobre el NavHost, sin SYSTEM_ALERT_WINDOW): globo arrastrable
 * con el descanso en curso. La posición (distancia al borde inferior-derecho, en px, lógica en
 * [RestBubblePosition]) se recuerda
 * mientras la actividad vive. Por defecto queda abajo a la derecha, por encima de la barra
 * Anterior/Siguiente.
 */
@Composable
fun RestBubbleHost(viewModel: RestBubbleViewModel = hiltViewModel()) {
    val state by viewModel.bubble.collectAsStateWithLifecycle()
    val bubbleState = state ?: return
    val density = LocalDensity.current
    val defaultEnd = with(density) { 16.dp.toPx() }
    val defaultBottom = with(density) { 96.dp.toPx() }
    var endPx by rememberSaveable { mutableFloatStateOf(defaultEnd) }
    var bottomPx by rememberSaveable { mutableFloatStateOf(defaultBottom) }
    var size by remember { mutableStateOf(IntSize.Zero) }

    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        val maxW = constraints.maxWidth.toFloat()
        val maxH = constraints.maxHeight.toFloat()
        val clamped = RestBubblePosition.clamp(endPx, bottomPx, maxW, maxH, size.width.toFloat(), size.height.toFloat())
        val clampedEnd = clamped.first
        val clampedBottom = clamped.second
        RestBubble(
            state = bubbleState,
            onClose = viewModel::close,
            onAdd = viewModel::addThirtySeconds,
            onFinishedTimeout = viewModel::onFinishedTimeout,
            onDrag = { dx, dy ->
                // Se lee el estado vigente (no los valores de la composición que creó el gesto).
                val next = RestBubblePosition.drag(endPx, bottomPx, dx, dy, maxW, maxH, size.width.toFloat(), size.height.toFloat())
                endPx = next.first
                bottomPx = next.second
            },
            modifier = Modifier
                .align(Alignment.TopStart)
                .onSizeChanged { size = it }
                .offset { IntOffset((maxW - size.width - clampedEnd).roundToInt(), (maxH - size.height - clampedBottom).roundToInt()) },
        )
    }
}

/** Globo sin estado propio salvo expandido/colapsado. Tocar alterna "+30 s" y "Saltar". */
@Composable
fun RestBubble(
    state: RestBubbleState,
    onClose: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    onFinishedTimeout: () -> Unit = {},
    onDrag: (dx: Float, dy: Float) -> Unit = { _, _ -> },
) {
    var expanded by remember { mutableStateOf(false) }
    // `pointerInput(Unit)` no se reinicia: sin esto el gesto usaría el `onDrag` de la primera composición.
    val currentOnDrag by rememberUpdatedState(onDrag)
    LaunchedEffect(state.finished) {
        if (state.finished) {
            delay(RestSessions.FINISHED_VISIBLE_MILLIS)
            onFinishedTimeout()
        }
    }
    val clock = RestSessions.formatClock(state.remainingSeconds)
    val kindLabel = if (state.kind == RestKind.BETWEEN_EXERCISES) "Descanso entre ejercicios" else "Descanso"
    val description = if (state.finished) "$kindLabel terminado" else "$kindLabel, quedan $clock"
    val container = if (state.finished) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
    val content = if (state.finished) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = container,
        contentColor = content,
        shadowElevation = 6.dp,
        modifier = modifier
            .testTag("restBubble")
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    currentOnDrag(drag.x, drag.y)
                }
            }
            .clickable(onClickLabel = "Mostrar u ocultar opciones del descanso") { expanded = !expanded },
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = if (expanded) 4.dp else 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (state.finished) "¡Listo!" else clock,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("restTimerLabel"),
                )
                IconButton(onClick = onClose, modifier = Modifier.size(40.dp).testTag("restBubbleClose")) {
                    Icon(Icons.Default.Close, contentDescription = "Detener descanso")
                }
            }
            if (expanded) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(end = 12.dp)) {
                    TextButton(onClick = onAdd, modifier = Modifier.testTag("restBubbleAdd").semantics { contentDescription = "Añadir 30 segundos al descanso" }) {
                        Text("+30 s", color = content)
                    }
                    TextButton(onClick = onClose, modifier = Modifier.testTag("restBubbleSkip").semantics { contentDescription = "Saltar el descanso" }) {
                        Text("Saltar", color = content)
                    }
                }
            }
        }
    }
}
