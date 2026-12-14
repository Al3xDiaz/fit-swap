package com.example.fitswap.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue

/**
 * Campo numérico con estado de texto LOCAL (ver [NumericInput]). Notifica el valor parseado
 * (`null` si está vacío o es inválido) y solo adopta [value] cuando cambia por una causa distinta
 * de lo que el usuario acaba de escribir. Decimal si [maxDecimals] > 0 (acepta '.' o ','), si no entero.
 * [maxIntDigits] y [maxDecimals] son el límite de cifras de cada campo y se documentan en cada uso.
 */
@Composable
fun NumericTextField(
    value: Double?,
    onValueChange: (Double?) -> Unit,
    label: String?,
    maxIntDigits: Int,
    maxDecimals: Int,
    modifier: Modifier = Modifier,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: String? = null,
) {
    NumericFieldCore(
        externalValue = value,
        externalText = value?.let(NumericInput::format).orEmpty(),
        onTextEdited = { onValueChange(NumericInput.parse(it)) },
        label = label,
        maxIntDigits = maxIntDigits,
        maxDecimals = maxDecimals,
        modifier = modifier,
        trailingIcon = trailingIcon,
        supportingText = supportingText,
    )
}

/** Variante entera de [NumericTextField] (reps, calorías, bpm...). */
@Composable
fun IntTextField(
    value: Int?,
    onValueChange: (Int?) -> Unit,
    label: String?,
    maxDigits: Int,
    modifier: Modifier = Modifier,
) {
    NumericFieldCore(
        externalValue = value?.toDouble(),
        externalText = value?.toString().orEmpty(),
        onTextEdited = { onValueChange(NumericInput.parseInt(it)) },
        label = label,
        maxIntDigits = maxDigits,
        maxDecimals = 0,
        modifier = modifier,
    )
}

/**
 * Variante para pantallas cuyo estado ya es texto (ViewModels con `String`): [text] es el valor
 * externo y [onTextChange] recibe el texto aceptado (con '.' como separador; puede ser "16." o "").
 */
@Composable
fun NumericTextField(
    text: String,
    onTextChange: (String) -> Unit,
    label: String?,
    maxIntDigits: Int,
    maxDecimals: Int,
    modifier: Modifier = Modifier,
) {
    NumericFieldCore(
        externalValue = NumericInput.parse(text),
        externalText = text.replace(',', '.'),
        onTextEdited = onTextChange,
        label = label,
        maxIntDigits = maxIntDigits,
        maxDecimals = maxDecimals,
        modifier = modifier,
    )
}

@Composable
private fun NumericFieldCore(
    externalValue: Double?,
    externalText: String,
    onTextEdited: (String) -> Unit,
    label: String?,
    maxIntDigits: Int,
    maxDecimals: Int,
    modifier: Modifier,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: String? = null,
) {
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(externalText, TextRange(externalText.length)))
    }
    var pendingEchoes by remember { mutableStateOf<List<Double?>>(emptyList()) }

    // Solo se reacciona cuando cambia el valor externo; si es eco de lo escrito, no se toca el campo.
    LaunchedEffect(externalValue) {
        val result = NumericInput.reconcile(field.text, externalValue, pendingEchoes)
        pendingEchoes = result.pendingEchoes
        if (result.adoptExternal) field = TextFieldValue(externalText, TextRange(externalText.length))
    }

    OutlinedTextField(
        value = field,
        onValueChange = { proposed ->
            if (proposed.text == field.text) {
                field = proposed // solo cursor/selección
            } else {
                val accepted = NumericInput.filterInput(proposed.text, maxIntDigits, maxDecimals)
                if (accepted != null) {
                    field = proposed.copy(text = accepted)
                    pendingEchoes = NumericInput.recordEmission(pendingEchoes, NumericInput.parse(accepted))
                    onTextEdited(accepted)
                }
            }
        },
        label = label?.let { { Text(it) } },
        trailingIcon = trailingIcon,
        supportingText = supportingText?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (maxDecimals > 0) KeyboardType.Decimal else KeyboardType.Number,
            imeAction = ImeAction.Done,
        ),
        modifier = modifier,
    )
}
