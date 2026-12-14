package com.example.fitswap.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Estado visible del guardado automático de un campo. */
enum class AutoSaveStatus {
    /** Sin cambios pendientes: no se muestra nada. */
    Idle,
    /** Hay un cambio válido esperando el debounce o la pérdida de foco. */
    Pending,
    /** Guardando (el resultado real todavía no llegó). */
    Saving,
    /** Guardado confirmado; vuelve a [Idle] pasado [AutoSaver.savedDisplayMs]. */
    Saved,
    /** El guardado falló; se reintenta con el siguiente cambio, al perder el foco o al salir. */
    Error,
    /** El valor escrito no es válido: no se guarda. */
    Invalid,
}

/**
 * Guardado automático con debounce, sin Compose (probable en JVM con tiempo virtual).
 *
 * Reglas:
 * - [onChange] con un valor válido distinto del último guardado -> [AutoSaveStatus.Pending] y se
 *   guarda tras [debounceMs] sin nuevos cambios; cada cambio reinicia la espera.
 * - [onFocusChanged] (false) y [flush] guardan YA lo pendiente (perder foco, ON_STOP, salir).
 * - Un valor inválido no se guarda nunca ([AutoSaveStatus.Invalid]).
 * - Un valor para el que [requiresBlur] es true (p. ej. campo vacío = borrar) nunca se guarda
 *   con el campo enfocado: espera a perder el foco.
 * - No se guarda dos veces el mismo valor (ni el último guardado ni el que va en vuelo).
 * - Si [save] devuelve false o lanza, el estado es [AutoSaveStatus.Error] y el valor sigue pendiente:
 *   el siguiente cambio (o perder el foco / [flush]) lo reintenta.
 * - [save] se ejecuta de forma secuencial. Debe usarse desde un único hilo (el principal).
 *
 * [save] debe ser robusto a que quien lo llama se cancele (p. ej. lanzar el trabajo real en el
 * scope del ViewModel), porque al salir de la pantalla el [flush] final puede quedar sin scope.
 */
class AutoSaver<T>(
    private val scope: CoroutineScope,
    initial: T,
    private val debounceMs: Long = DEFAULT_DEBOUNCE_MS,
    val savedDisplayMs: Long = DEFAULT_SAVED_DISPLAY_MS,
    private val isValid: (T) -> Boolean = { true },
    private val requiresBlur: (T) -> Boolean = { false },
    private val save: suspend (T) -> Boolean,
) {
    private val _status = MutableStateFlow(AutoSaveStatus.Idle)
    val status: StateFlow<AutoSaveStatus> = _status

    private var lastSaved: T = initial
    private var latest: T = initial
    private var inFlight: Boolean = false
    private var inFlightValue: T? = null
    private var focused = false
    private var debounceJob: Job? = null
    private var saveJob: Job? = null
    private var fadeJob: Job? = null
    private var saveSeq = 0

    /** El usuario editó el campo. */
    fun onChange(value: T) {
        latest = value
        debounceJob?.cancel()
        fadeJob?.cancel()
        when {
            !isValid(value) -> _status.value = AutoSaveStatus.Invalid
            value == lastSaved && !inFlight -> _status.value = AutoSaveStatus.Idle
            else -> {
                if (!inFlight) _status.value = AutoSaveStatus.Pending
                debounceJob = scope.launch {
                    delay(debounceMs)
                    if (!(requiresBlur(latest) && focused)) commit()
                }
            }
        }
    }

    fun onFocusChanged(hasFocus: Boolean) {
        focused = hasFocus
        if (!hasFocus) flush()
    }

    /** Guarda ya lo pendiente (si es válido y distinto de lo guardado). Devuelve el trabajo de guardado, si lo hay. */
    fun flush(): Job? {
        debounceJob?.cancel()
        return commit()
    }

    /** Valor que llega desde la fuente de verdad: se adopta como "ya guardado" solo sin cambios del usuario en curso. */
    fun syncExternal(value: T) {
        val quiet = _status.value == AutoSaveStatus.Idle || _status.value == AutoSaveStatus.Saved
        if (quiet && !inFlight) {
            lastSaved = value
            latest = value
        }
    }

    /** Cancela esperas (no un guardado ya lanzado, que termina por su cuenta). */
    fun cancelPending() {
        debounceJob?.cancel()
        fadeJob?.cancel()
    }

    private fun commit(): Job? {
        val value = latest
        if (!isValid(value)) {
            _status.value = AutoSaveStatus.Invalid
            return null
        }
        if (inFlight && inFlightValue == value) return saveJob
        if (value == lastSaved) {
            if (!inFlight && _status.value != AutoSaveStatus.Saved) _status.value = AutoSaveStatus.Idle
            return null
        }
        val previous = saveJob
        val id = ++saveSeq
        inFlight = true
        inFlightValue = value
        _status.value = AutoSaveStatus.Saving
        val job = scope.launch {
            previous?.join()
            val ok = try {
                save(value)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            if (id == saveSeq) { inFlight = false; inFlightValue = null }
            if (ok) lastSaved = value
            if (latest == value) {
                _status.value = if (ok) AutoSaveStatus.Saved else AutoSaveStatus.Error
                if (ok) scheduleFade()
            } else if (!isValid(latest)) {
                _status.value = AutoSaveStatus.Invalid
            } else {
                _status.value = AutoSaveStatus.Pending
            }
            // Si el usuario ya escribió algo más, su propio onChange/debounce gobierna el estado.
        }
        saveJob = job
        return job
    }

    private fun scheduleFade() {
        fadeJob?.cancel()
        fadeJob = scope.launch {
            delay(savedDisplayMs)
            if (_status.value == AutoSaveStatus.Saved) _status.value = AutoSaveStatus.Idle
        }
    }

    companion object {
        const val DEFAULT_DEBOUNCE_MS = 1_200L
        const val DEFAULT_SAVED_DISPLAY_MS = 2_000L
    }
}

/**
 * Crea y recuerda un [AutoSaver] ligado a la pantalla: sincroniza el valor externo, guarda al
 * pasar a segundo plano (ON_STOP) y al salir de la composición, sin perder ni duplicar el cambio.
 */
@Composable
fun <T> rememberAutoSaver(
    externalValue: T,
    isValid: (T) -> Boolean = { true },
    requiresBlur: (T) -> Boolean = { false },
    debounceMs: Long = AutoSaver.DEFAULT_DEBOUNCE_MS,
    save: suspend (T) -> Boolean,
): AutoSaver<T> {
    val currentSave by rememberUpdatedState(save)
    val scope = remember { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    val saver = remember {
        AutoSaver(
            scope = scope,
            initial = externalValue,
            debounceMs = debounceMs,
            isValid = isValid,
            requiresBlur = requiresBlur,
            save = { currentSave(it) },
        )
    }
    LaunchedEffect(externalValue) { saver.syncExternal(externalValue) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { saver.flush() }
    DisposableEffect(saver) {
        onDispose {
            val pending = saver.flush()
            saver.cancelPending()
            // El scope vive hasta que termine el último guardado lanzado.
            if (pending == null) scope.cancel() else pending.invokeOnCompletion { scope.cancel() }
        }
    }
    return saver
}

/** Icono de estado para usar como `trailingIcon`; no dibuja nada en [AutoSaveStatus.Idle] ni [AutoSaveStatus.Invalid]. */
@Composable
fun AutoSaveStatusIcon(
    saver: AutoSaver<*>,
    modifier: Modifier = Modifier,
    tag: String = "autoSaveIcon",
) {
    val status by saver.status.collectAsState()
    AutoSaveStatusIcon(status, modifier, tag)
}

@Composable
fun AutoSaveStatusIcon(
    status: AutoSaveStatus,
    modifier: Modifier = Modifier,
    tag: String = "autoSaveIcon",
) {
    val visible = status == AutoSaveStatus.Pending || status == AutoSaveStatus.Saving ||
        status == AutoSaveStatus.Saved || status == AutoSaveStatus.Error
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut(tween(600)), modifier = modifier) {
        when (status) {
            AutoSaveStatus.Saved -> Icon(
                Icons.Filled.CloudDone, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag(tag).semantics { contentDescription = "Guardado" },
            )
            AutoSaveStatus.Error -> Icon(
                Icons.Filled.ErrorOutline, contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag(tag).semantics { contentDescription = "No se pudo guardar" },
            )
            else -> {
                val spinning = status == AutoSaveStatus.Saving
                val angle by rememberInfiniteTransition(label = "sync").animateFloat(
                    initialValue = 0f, targetValue = 360f,
                    animationSpec = infiniteRepeatable(tween(1_000, easing = LinearEasing), RepeatMode.Restart),
                    label = "syncAngle",
                )
                Icon(
                    Icons.Filled.Sync, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag(tag).rotate(if (spinning) angle else 0f)
                        .semantics { contentDescription = "Guardando…" },
                )
            }
        }
    }
}
