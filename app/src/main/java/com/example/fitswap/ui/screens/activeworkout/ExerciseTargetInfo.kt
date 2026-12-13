package com.example.fitswap.ui.screens.activeworkout

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.fitswap.domain.model.RoutineExercise
import java.util.Locale

/** Texto "Objetivo: 6–10 reps · RIR 1–2 · descanso 2,5 min" del esquema estructurado. */
internal fun targetSummary(re: RoutineExercise, repUnit: String = "reps"): String? {
    if (!re.hasStructuredScheme) return null
    val parts = mutableListOf<String>()
    val min = re.repsMin!!
    val max = re.repsMax ?: min
    parts += (if (min == max) "$min" else "$min–$max") + " $repUnit"
    re.rirMin?.let { lo ->
        val hi = re.rirMax ?: lo
        parts += "RIR " + if (lo == hi) "$lo" else "$lo–$hi"
    }
    if (re.lastSetRir == 0) parts += "última al fallo"
    re.restSeconds?.let { parts += "descanso ${restText(it)}" }
    return "Objetivo: " + parts.joinToString(" · ")
}

private fun restText(seconds: Int): String = when {
    seconds < 60 -> "$seconds s"
    seconds % 60 == 0 -> "${seconds / 60} min"
    else -> String.format(Locale.forLanguageTag("es"), "%.1f min", seconds / 60.0)
}

/** "Anterior: 40 kg × 10 · 9 · 8" y, si ya llegó al tope del rango, la sugerencia de subir peso. */
internal fun previousSessionSummary(session: PreviousSession): String =
    if (session.sets.map { it.weightKg }.distinct().size == 1) {
        "Anterior: ${formatKg(session.topWeightKg)} kg × " + session.sets.joinToString(" · ") { "${it.reps}" }
    } else {
        "Anterior: " + session.sets.joinToString(" · ") { "${formatKg(it.weightKg)} kg × ${it.reps}" }
    }

private fun formatKg(kg: Double): String = if (kg % 1.0 == 0.0) "%.0f".format(kg) else "%.1f".format(kg)

@Composable
fun ExerciseTargetInfo(
    plannedExercise: RoutineExercise?,
    previousSession: PreviousSession?,
    modifier: Modifier = Modifier,
) {
    val target = plannedExercise?.let(::targetSummary)
    if (target == null && previousSession == null) return
    Column(modifier = modifier.testTag("exerciseTargetInfo")) {
        target?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        previousSession?.let {
            Text(previousSessionSummary(it), style = MaterialTheme.typography.bodyMedium)
            if (it.reachedTopOfRange(plannedExercise?.let { p -> p.repsMax ?: p.repsMin })) {
                Text(
                    "Llegaste al tope del rango: hoy prueba un poco más de peso.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 2.dp).testTag("progressionHint"),
                )
            }
        }
    }
}
